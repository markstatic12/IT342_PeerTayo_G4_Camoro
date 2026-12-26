/* What Tayo says on each screen. A step points at the first visible match of `at`; steps with nothing to point at are skipped.
   `fresh` decides who gets the guide without asking: only people who haven't done the thing yet. Everyone else opens it with "?". */

const NAV = (to) => `.mainnav a[href="${to}"]`;

const GUIDES = [
  {
    id: 'home', path: /^\/dashboard/,
    fresh: (me) => me.submitted === 0 && me.made === 0,
    steps: ({ name, facilitator }) => [
      { title: `Hi ${name}, I’m Tayo!`, text: 'PeerTayo is where groupmates rate each other’s work. Let me show you around. It takes less than a minute.', next: 'Show me' },
      { at: NAV('/pending-evaluations'), title: 'To rate', text: 'Everyone you still need to rate is in here. The yellow number tells you how many are left.' },
      { at: NAV('/my-results'), title: 'My results', text: 'This is how your group rated you: your average, all ten criteria, and what they wrote.' },
      { at: NAV('/completed'), title: 'Submitted', text: 'The ratings you gave are kept here. You can look back at them, but you can’t change them.' },
      facilitator
        ? { at: `.side__new, ${NAV('/forms-created')}`, title: 'Your own forms', text: 'Start here to send a form to your class or group. It’s four short steps, and I’ll be there to help.' }
        : { at: '.side__new', title: 'Leading the group?', text: 'Teachers and leaders can send their own forms from here. If you’re only rating groupmates, you can skip this.' },
      { at: '.guide-btn', title: 'Need me again?', text: 'Press this on any screen and I’ll explain what you’re looking at.', next: 'Got it' },
    ],
  },
  {
    id: 'rate', path: /^\/evaluate/,
    fresh: (me) => me.submitted === 0,
    steps: () => [
      { at: '.rating__row', title: 'One circle on every line', text: 'Read the line, then click a circle. 1 is poor, 3 is fair, 5 is excellent. All ten lines need an answer.' },
      { at: '.rate__comment', title: 'Say it kindly', text: 'You can add a comment if you like: one thing they did well, and one thing to work on.' },
      { at: '.rate__head', title: 'Will they know it’s you?', text: 'It says so right here, under their name. Check it before you start.' },
      { at: '.rate__submit', title: 'Then submit', text: 'You can’t change a rating after this, so give it one last look. Then you move on to the next person.', next: 'Start rating' },
    ],
  },
  {
    id: 'to-rate', path: /^\/pending-evaluations/,
    steps: () => [
      { at: '.next', title: 'Not sure who’s first?', text: 'I’ve picked for you. This is the form that’s due soonest, so start here and work down.' },
      { at: '.todo > header', title: 'One card for each form', text: 'They’re in order of deadline, with the days you have left. The bar shows how many people you’ve rated.' },
      { at: '.todo__names', title: 'Your name', text: 'This tells you if your groupmates will see who gave the rating.' },
      { at: '.todo__person', title: 'Pick a person', text: 'Press Rate and answer ten lines. You can do one person now and the rest later.' },
      { at: '.empty', title: 'You’re clear', text: 'Nobody is waiting on you. When someone sends your group a form, the names show up here.' },
    ],
  },
  {
    id: 'my-results', path: /^\/my-results/,
    steps: () => [
      { at: '.release', title: 'Not out yet', text: 'Your group has rated you on this one, but the results aren’t released. You’ll see them here once they are.' },
      { at: '.result__score', title: 'Your average', text: 'The form’s name is on top, then your average out of 5. Your highest and lowest criteria are below it.' },
      { at: '.result > .sheet', title: 'The ten criteria', text: 'Longer bars are better. A red bar is below 3, so that’s the first thing to work on.' },
      { at: '.choices', title: 'One form or all of them', text: 'Pick a form to see just that one, or go back to all of them together.' },
      { at: '.result > .sheet:last-child', title: 'What they wrote', text: 'Comments from your group. Names only appear if the form was set to show them.' },
      { at: '.empty', title: 'Nothing here yet', text: 'After your group rates you, your averages appear here once the results are released. You’ll get a notification.' },
    ],
  },
  {
    id: 'submitted', path: /^\/completed/,
    steps: () => [
      { at: '.picker button', title: 'Forms you’ve answered', text: 'Pick one to see what you gave each person.' },
      { at: '.given__people', title: 'Switch between people', text: 'The number beside each name is the average you gave them.' },
      { at: '.empty', title: 'Nothing here yet', text: 'After you rate a groupmate, you can look back at it here.' },
    ],
  },
  {
    id: 'new-form', path: /^\/forms-created\/new/,
    fresh: (me) => me.made === 0,
    steps: () => [
      { at: '.steps', title: 'Four short steps', text: 'Say what the form is for, add the group, choose if names show, then check it. You can go back to any step.' },
      { at: '.maker__step > .panel', title: 'Before you start', text: 'Everyone you add needs a PeerTayo account first. The ten criteria are already in every form, so you don’t write any.' },
      { at: '.maker__nav', title: 'Nothing is sent yet', text: 'Your group only hears about the form when you press Send at the last step.', next: 'Let’s go' },
    ],
  },
  {
    id: 'edit-form', path: /^\/forms-created\/[^/]+\/edit/,
    steps: () => [
      { at: '.maker__main > .panel', title: 'What you can change', text: 'The title, the instructions and the deadline. People and names are locked once a form is sent.' },
      { at: '.maker__send', title: 'Save when you’re done', text: 'Nothing changes for the group until you save.' },
    ],
  },
  {
    id: 'class', path: /^\/forms-created\/[^/]+\/results/,
    fresh: (me) => me.made === 1,
    steps: () => [
      { at: '.stats', title: 'The class at a glance', text: 'The group’s average, how many ratings are in, and the strongest and lowest criteria.' },
      { at: '.release', title: 'You decide when', text: 'Your group can’t see any of this yet. Press Release results when you’re ready, and everyone who was rated gets notified.' },
      { at: '.record', title: 'One line for each person', text: 'Darker blue is a higher score, and red is below 3. Open a name to read their comments.' },
      { at: '.page-head__actions', title: 'Keep a copy', text: 'Extend the deadline if people are late, or download everything to open in Excel.' },
      { at: '.empty', title: 'Waiting for ratings', text: 'The averages fill in here as your group submits. They get a reminder before the deadline.' },
    ],
  },
  {
    id: 'person', path: /^\/forms-created\/[^/]+\/evaluatee/,
    steps: () => [
      { at: '.result__score', title: 'One person’s average', text: 'Everything the group gave this person on this form, averaged out of 5.' },
      { at: '.page-head .tabs', title: 'See each rating', text: 'Switch here to see who gave which score. It’s only there when names are shown.' },
      { at: '.empty', title: 'No ratings yet', text: 'Their scores appear here as groupmates submit.' },
    ],
  },
  {
    id: 'forms', path: /^\/forms-created/,
    steps: () => [
      { at: '.stats--pick', title: 'Your forms, sorted', text: 'Press a box to see only those. “Needs a look” means a deadline is near or nobody answered.' },
      { at: '.form-table li', title: 'Open a form', text: 'Press the title for the class results. The three dots let you release the results, extend the deadline and more.' },
      { at: '.empty', title: 'Your first form', text: 'Press New form, add your group and set a deadline. I’ll walk you through it.' },
    ],
  },
  {
    id: 'settings', path: /^\/settings/,
    steps: () => [
      { at: '.settings .panel', title: 'Your name', text: 'This is what groupmates see on every form, so use the name they know.' },
      { at: '.prefs', title: 'What reaches you', text: 'Turn off any news you don’t need. These switches cover both the bell and your email.' },
    ],
  },
];

export const guideFor = (path) => GUIDES.find((g) => g.path.test(path));

/* Which guides this account has already been shown, on this browser */
const KEY = 'peertayo-guide';
const read = () => { try { return JSON.parse(localStorage.getItem(KEY)) ?? {}; } catch { return {}; } };
export const wasShown = (userId, id) => !!read()[userId]?.includes(id);
export function markShown(userId, id) {
  const all = read();
  if (all[userId]?.includes(id)) return;
  localStorage.setItem(KEY, JSON.stringify({ ...all, [userId]: [...(all[userId] ?? []), id] }));
}

const EVENT = 'peertayo:guide';
export const askTayo = () => window.dispatchEvent(new Event(EVENT));
export const onAskTayo = (run) => { window.addEventListener(EVENT, run); return () => window.removeEventListener(EVENT, run); };
