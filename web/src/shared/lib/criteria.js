/** The ten fixed criteria, in the order (and with the ids) the backend seeds them. */
export const CRITERIA = [
  { id: 1, name: 'Quality of Work', short: 'Quality', tick: 'Quality', desc: 'Work is accurate, thorough and well organized.' },
  { id: 2, name: 'Reliability & Dependability', short: 'Reliability', tick: 'Reliability', desc: 'Does what they said they would do.' },
  { id: 3, name: 'Collaboration & Teamwork', short: 'Teamwork', tick: 'Teamwork', desc: 'Works well with others and helps the group along.' },
  { id: 4, name: 'Communication Skills', short: 'Communication', tick: 'Comms', desc: 'Explains clearly, listens, and replies on time.' },
  { id: 5, name: 'Initiative & Proactiveness', short: 'Initiative', tick: 'Initiative', desc: 'Starts on things without having to be asked.' },
  { id: 6, name: 'Problem Solving', short: 'Problem solving', tick: 'Problem solving', desc: 'Thinks problems through and offers workable fixes.' },
  { id: 7, name: 'Professionalism & Conduct', short: 'Conduct', tick: 'Conduct', desc: 'Stays respectful, honest and positive.' },
  { id: 8, name: 'Time Management', short: 'Time', tick: 'Time', desc: 'Meets deadlines without rushing the work.' },
  { id: 9, name: 'Adaptability & Learning', short: 'Adaptability', tick: 'Adapting', desc: 'Takes feedback well and adjusts to change.' },
  { id: 10, name: 'Overall Contribution', short: 'Contribution', tick: 'Overall', desc: 'Their overall share in what the group produced.' },
];

export const SCALE = [
  { value: 1, label: 'Poor' },
  { value: 2, label: 'Below average' },
  { value: 3, label: 'Fair' },
  { value: 4, label: 'Good' },
  { value: 5, label: 'Excellent' },
];

/** Averages below this are written in red, the way failing marks are. */
export const LOW_SCORE = 3;
export const MAX_COMMENT = 1000;
