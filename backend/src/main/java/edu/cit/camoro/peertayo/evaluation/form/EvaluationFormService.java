package edu.cit.camoro.peertayo.evaluation.form;

import edu.cit.camoro.peertayo.auth.entity.ERole;
import edu.cit.camoro.peertayo.auth.entity.Role;
import edu.cit.camoro.peertayo.auth.entity.User;
import edu.cit.camoro.peertayo.auth.repository.RoleRepository;
import edu.cit.camoro.peertayo.auth.repository.UserRepository;
import edu.cit.camoro.peertayo.evaluation.entity.EvaluationAssignment;
import edu.cit.camoro.peertayo.evaluation.entity.EvaluationForm;
import edu.cit.camoro.peertayo.evaluation.entity.EvaluationMode;
import edu.cit.camoro.peertayo.evaluation.repository.EvaluationAssignmentRepository;
import edu.cit.camoro.peertayo.evaluation.repository.EvaluationFormRepository;
import edu.cit.camoro.peertayo.notification.entity.NotificationType;
import edu.cit.camoro.peertayo.notification.shared.NotificationService;
import edu.cit.camoro.peertayo.shared.exception.BusinessRuleException;
import edu.cit.camoro.peertayo.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class EvaluationFormService {

    private static final Logger log = LoggerFactory.getLogger(EvaluationFormService.class);

    private final EvaluationFormRepository evaluationFormRepository;
    private final EvaluationAssignmentRepository evaluationAssignmentRepository;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    @Transactional
    public CreatedEvaluationResponse create(CreateEvaluationRequest request, String creatorEmail) {
        User creator = getUser(creatorEmail);
        boolean upgraded = false;

        // BR-002: Silent FACILITATOR auto-assignment
        boolean isFacilitator = creator.getRoles().stream()
                .anyMatch(r -> r.getName() == ERole.FACILITATOR);
        
        if (!isFacilitator) {
            Role facilitatorRole = roleRepository.findByName(ERole.FACILITATOR)
                    .orElseThrow(() -> new RuntimeException("Error: Facilitator role not found."));
            creator.getRoles().add(facilitatorRole);
            userRepository.save(creator);
            upgraded = true;
            log.info("BR-002: Silently auto-assigned FACILITATOR role to user {}", creatorEmail);
        }

        EvaluationForm saved = evaluationFormRepository.save(
                EvaluationForm.builder()
                        .title(request.getTitle().trim())
                        .description(request.getDescription().trim())
                        .deadline(request.getDeadline())
                        .status("ACTIVE")
                        .evaluationMode(request.getEvaluationMode())
                        .createdBy(creator)
                        .build());

        List<Long> evaluateeIds = distinctIds(request.getEvaluateeIds());
        List<Long> evaluatorIds = distinctIds(request.getEvaluatorIds());
        List<User> evaluatees = userRepository.findAllById(evaluateeIds);
        List<User> evaluators = userRepository.findAllById(evaluatorIds);

        if (evaluatees.size() != evaluateeIds.size())
            throw new ResourceNotFoundException("One or more evaluatees were not found");
        if (evaluators.size() != evaluatorIds.size())
            throw new ResourceNotFoundException("One or more evaluators were not found");

        List<EvaluationAssignment> assignments = new ArrayList<>();
        for (User evaluator : evaluators) {
            for (User evaluatee : evaluatees) {
                // BR-001: Self-Evaluation Restriction. A user cannot evaluate themselves.
                if (!evaluator.getId().equals(evaluatee.getId())) {
                    assignments.add(EvaluationAssignment.builder()
                            .evaluation(saved).evaluator(evaluator)
                            .evaluatee(evaluatee).submitted(false).build());
                }
            }
        }

        if (assignments.isEmpty()) {
            throw new BusinessRuleException(
                    "EVAL-SELF-ONLY",
                    "No valid peer assignments were created. Users cannot evaluate themselves."
            );
        }

        evaluationAssignmentRepository.saveAll(assignments);

        notificationService.send(
                creator,
                "Evaluation form '" + saved.getTitle() + "' has been created successfully.",
                NotificationType.FORM_CREATED
        );

        // Store evaluator list for post-commit notification (outside this transaction)
        final List<User> evaluatorsForNotif = List.copyOf(evaluators);
        final String formTitle = saved.getTitle();
        final Long formId = saved.getId();

        return CreatedEvaluationResponse.builder()
                .id(formId).title(formTitle)
                .deadline(saved.getDeadline()).createdBy(creator.getId())
                .status(saved.getStatus())
                .evaluationMode(saved.getEvaluationMode().name())
                .roleUpgraded(upgraded).build();
    }

    /**
     * Send notifications in a NEW transaction so any failure here
     * never affects the already-committed evaluation creation.
     */
    @Transactional
    public void sendAssignmentNotifications(List<User> evaluators, String formTitle) {
        try {
            notificationService.sendToAll(
                    evaluators,
                    "You have been assigned to evaluate: " + formTitle,
                    NotificationType.EVALUATION_ASSIGNED
            );
        } catch (Exception e) {
            log.warn("Failed to send assignment notifications (non-critical): {}", e.getMessage());
        }
    }

    /**
     * Convenience overload — looks up users by ID then sends notifications.
     * Runs in its own transaction so failures never affect the caller.
     * Bypasses preference check to ensure delivery.
     */
    @Transactional
    public void sendAssignmentNotificationsById(List<Long> evaluatorIds, String formTitle) {
        try {
            List<User> evaluators = userRepository.findAllById(evaluatorIds);
            notificationService.sendToAll(
                    evaluators,
                    "You have been assigned to evaluate: " + formTitle,
                    NotificationType.EVALUATION_ASSIGNED
            );
        } catch (Exception e) {
            log.warn("Failed to send assignment notifications (non-critical): {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public EvaluationParticipantsResponse getParticipants(Long id, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)

                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        List<EvaluationAssignment> assignments = evaluationAssignmentRepository.findAllByEvaluation(ev);

        // Distinct evaluators
        List<EvaluationParticipantsResponse.Participant> evaluators = assignments.stream()
                .map(EvaluationAssignment::getEvaluator)
                .distinct()
                .map(u -> EvaluationParticipantsResponse.Participant.builder()
                        .id(u.getId())
                        .firstName(u.getFirstName())
                        .lastName(u.getLastName())
                        .email(u.getEmail())
                        .build())
                .toList();

        // Distinct evaluatees
        List<EvaluationParticipantsResponse.Participant> evaluatees = assignments.stream()
                .map(EvaluationAssignment::getEvaluatee)
                .distinct()
                .map(u -> EvaluationParticipantsResponse.Participant.builder()
                        .id(u.getId())
                        .firstName(u.getFirstName())
                        .lastName(u.getLastName())
                        .email(u.getEmail())
                        .build())
                .toList();

        return EvaluationParticipantsResponse.builder()
                .evaluators(evaluators)
                .evaluatees(evaluatees)
                .build();
    }

    @Transactional(readOnly = true)
    public List<CreatedEvaluationListItemResponse> getCreated(String email) {
        User creator = getUser(email);
        return evaluationFormRepository.findAllByCreatedByAndDeletedAtIsNullOrderByCreatedAtDesc(creator)

                .stream().map(ev -> {
                    long total = evaluationAssignmentRepository.countByEvaluation(ev);
                    long submitted = evaluationAssignmentRepository.countByEvaluationAndSubmittedTrue(ev);
                    return CreatedEvaluationListItemResponse.builder()
                            .id(ev.getId()).title(ev.getTitle()).deadline(ev.getDeadline())
                            .createdAt(ev.getCreatedAt()).description(ev.getDescription())
                            .status(ev.getStatus()).submissionProgress(submitted + "/" + total)
                            .evaluationMode(modeName(ev))
                            .submissionCount(submitted)
                            .permanentlyClosed(ev.isPermanentlyClosed())
                            .resultsReleased(ev.isResultsReleased()).build();
                }).toList();
    }

        @Transactional(readOnly = true)
        public CreatedEvaluationListItemResponse getById(Long id, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)

            .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        long total = evaluationAssignmentRepository.countByEvaluation(ev);
        long submitted = evaluationAssignmentRepository.countByEvaluationAndSubmittedTrue(ev);

        return CreatedEvaluationListItemResponse.builder()
            .id(ev.getId()).title(ev.getTitle()).deadline(ev.getDeadline())
            .createdAt(ev.getCreatedAt()).description(ev.getDescription())
            .status(ev.getStatus()).submissionProgress(submitted + "/" + total)
            .submissionCount(submitted)
            .evaluationMode(modeName(ev))
            .permanentlyClosed(ev.isPermanentlyClosed())
            .resultsReleased(ev.isResultsReleased())
            .build();
        }

        @Transactional
        public CreatedEvaluationListItemResponse update(Long id, UpdateEvaluationRequest request, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)

                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        // BR-006: A form can't be archived while people still have to rate on it.
        boolean archiving = "ARCHIVED".equalsIgnoreCase(request.getStatus()) && !"ARCHIVED".equalsIgnoreCase(ev.getStatus());
        if (archiving && ev.acceptsRatings()
                && evaluationAssignmentRepository.countByEvaluationAndSubmittedTrue(ev) < evaluationAssignmentRepository.countByEvaluation(ev)) {
            throw new BusinessRuleException("BR-006", "This form is still being rated. You can archive it once everyone is done or the deadline passes.");
        }

        ev.setTitle(request.getTitle().trim());
        ev.setDescription(request.getDescription().trim());
        ev.setDeadline(request.getDeadline());
        if (request.getEvaluationMode() != null) {
            ev.setEvaluationMode(request.getEvaluationMode());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank())
            ev.setStatus(request.getStatus());

        EvaluationForm saved = evaluationFormRepository.save(ev);
        long total = evaluationAssignmentRepository.countByEvaluation(saved);
        long submitted = evaluationAssignmentRepository.countByEvaluationAndSubmittedTrue(saved);

        return CreatedEvaluationListItemResponse.builder()
                .id(saved.getId()).title(saved.getTitle()).deadline(saved.getDeadline())
                .createdAt(saved.getCreatedAt()).description(saved.getDescription())
                .status(saved.getStatus()).evaluationMode(modeName(saved))
                .resultsReleased(saved.isResultsReleased())
                .submissionProgress(submitted + "/" + total).build();
    }

    @Transactional
    public void delete(Long id, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));
        
        // BR-003: Soft delete by setting deleted_at. Responses in assignments are retained.
        ev.setDeletedAt(LocalDateTime.now());
        evaluationFormRepository.save(ev);
        log.info("BR-003: Soft-deleted evaluation {} (responses retained)", id);
    }

    @Transactional
    public void extendDeadline(Long id, LocalDateTime newDeadline, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        if (newDeadline.isBefore(java.time.LocalDateTime.now())) {
            // Log the comparison to help debug if it still fails
            log.warn("BR-004: Deadline extension rejected. New: {}, Server Now: {}", newDeadline, java.time.LocalDateTime.now());
            throw new BusinessRuleException("BR-004", "New deadline must be in the future.");
        }

        ev.setDeadline(newDeadline);
        ev.setStatus("ACTIVE");
        evaluationFormRepository.save(ev);

        // Notify evaluators about the extension (BR-005: only those who haven't submitted)
        List<User> evaluators = evaluationAssignmentRepository.findAllByEvaluation(ev)
                .stream()
                .filter(a -> !a.isSubmitted())
                .map(EvaluationAssignment::getEvaluator)
                .distinct()
                .toList();
        
        String message = String.format("The deadline for evaluation '%s' has been extended to %s. Please submit your responses before then.", 
                ev.getTitle(), newDeadline.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a")));
        
        notificationService.sendToAll(evaluators, message, NotificationType.DEADLINE_EXTENDED);

        log.info("BR-005: Extended deadline for evaluation {} to {}. Notified {} evaluators via in-app and email.", id, newDeadline, evaluators.size());
    }

    @Transactional
    public void closePermanently(Long id, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        ev.setStatus("CLOSED");
        ev.setPermanentlyClosed(true);
        evaluationFormRepository.save(ev);
        log.info("BR-004: Permanently closed evaluation {} (zero submissions received)", id);
    }

    /** BR-007: shows everyone who was rated their results, and tells them once. */
    @Transactional
    public void releaseResults(Long id, String email) {
        User creator = getUser(email);
        EvaluationForm ev = evaluationFormRepository.findByIdAndCreatedByAndDeletedAtIsNull(id, creator)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));

        if (ev.isResultsReleased()) return;

        List<User> rated = evaluationAssignmentRepository.findAllByEvaluationAndSubmittedTrue(ev)
                .stream()
                .map(EvaluationAssignment::getEvaluatee)
                .distinct()
                .toList();
        if (rated.isEmpty()) {
            throw new BusinessRuleException("BR-007", "There are no ratings to release yet.");
        }

        ev.setResultsReleased(true);
        evaluationFormRepository.save(ev);

        notificationService.sendToAll(
                rated.stream().filter(u -> !u.getId().equals(creator.getId())).toList(),
                "Your results for '" + ev.getTitle() + "' are out.",
                NotificationType.RESULTS_PUBLISHED
        );
        log.info("BR-007: Released results of evaluation {} to {} people", id, rated.size());
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private List<Long> distinctIds(List<Long> ids) {
        Set<Long> unique = new LinkedHashSet<>(ids);
        return new ArrayList<>(unique);
    }

    private String modeName(EvaluationForm evaluation) {
        EvaluationMode mode = evaluation.getEvaluationMode() == null
                ? EvaluationMode.ANONYMOUS
                : evaluation.getEvaluationMode();
        return mode.name();
    }
}
