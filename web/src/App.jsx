import { BrowserRouter, Navigate, Route } from 'react-router-dom';
import { AuthProvider } from './features/auth/context/AuthContext';
import ToastProvider from './shared/toast/ToastProvider';
import SmoothRoutes from './shared/motion/SmoothRoutes';
import ProtectedRoute from './shared/routes/ProtectedRoute';
import RoleProtectedRoute from './shared/routes/RoleProtectedRoute';
import Guide from './shared/guide/Guide';
import AppLayout from './shared/layouts/AppLayout';
import AuthShell from './features/auth/AuthShell';
import AuthCallbackPage from './features/auth/callback/AuthCallbackPage';
import LoginPage from './features/auth/login/LoginPage';
import RegisterPage from './features/auth/register/RegisterPage';
import LandingPage from './features/landing/LandingPage';
import DashboardPage from './features/dashboard/DashboardPage';
import FormsCreatedPage from './features/evaluation/form/FormsCreatedPage';
import CreateEvaluationPage from './features/evaluation/form/CreateEvaluationPage';
import EvaluationResultsPage from './features/evaluation/results/EvaluationResultsPage';
import EvaluateeResultsPage from './features/evaluation/results/EvaluateeResultsPage';
import MyResultsPage from './features/evaluation/results/MyResultsPage';
import MyCompletedFormsPage from './features/evaluation/submission/MyCompletedFormsPage';
import PendingEvaluationsPage from './features/evaluation/submission/PendingEvaluationsPage';
import EvaluateFormPage from './features/evaluation/submission/EvaluateFormPage';
import SettingsPage from './features/settings/SettingsPage';

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <SmoothRoutes>
            <Route path="/" element={<LandingPage />} />

            <Route element={<AuthShell />}>
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/auth/callback" element={<AuthCallbackPage />} />
            </Route>

            <Route element={<ProtectedRoute />}>
              <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/pending-evaluations" element={<PendingEvaluationsPage />} />
                <Route path="/my-results" element={<MyResultsPage />} />
                <Route path="/completed" element={<MyCompletedFormsPage />} />
                <Route path="/settings" element={<SettingsPage />} />

                <Route element={<RoleProtectedRoute role="FACILITATOR" />}>
                  <Route path="/forms-created" element={<FormsCreatedPage />} />
                  <Route path="/forms-created/new" element={<CreateEvaluationPage key="new" />} />
                  <Route path="/forms-created/:id/edit" element={<CreateEvaluationPage key="edit" />} />
                  <Route path="/forms-created/:id/results" element={<EvaluationResultsPage />} />
                  <Route path="/forms-created/:id/evaluatee/:userId" element={<EvaluateeResultsPage />} />
                </Route>
              </Route>

              {/* Rating has its own frame so nothing competes with the sheet. */}
              <Route path="/evaluate" element={<EvaluateFormPage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </SmoothRoutes>
          <Guide />
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}
