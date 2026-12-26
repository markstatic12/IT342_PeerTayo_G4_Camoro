import Person from './Person';

const BLUE = '#1556e8';
const NAVY = '#1c3263';
const YELLOW = '#ffc629';
const CORAL = '#f0765a';

/** The whole group. Everyone's ID shows how their share was rated; one of them slept through it. */
export function GroupLineup({ className }) {
  return (
    <svg className={className} viewBox="0 0 860 372" role="img" aria-label="Five groupmates standing side by side. Four did the work; one has dozed off.">
      <g className="lineup__one"><Person x={18} y={44} scale={1.02} skin="brown" hair="curly" top="#fff" lace={BLUE} face="grin" rating={5} item="phone" /></g>
      <g className="lineup__one"><Person x={492} y={22} scale={1.08} skin="light" hair="long" hairColor="#3a2219" top={CORAL} collar={false} lace={NAVY} face="smile" rating={4} /></g>
      <g className="lineup__one"><Person x={184} y={14} scale={1.1} skin="tan" hair="part" top={BLUE} lace={YELLOW} face="smile" glasses rating={4} /></g>
      <g className="lineup__one"><Person x={648} y={58} scale={1} skin="deep" hair="crop" top={YELLOW} collar={false} lace={BLUE} face="asleep" rating={1} /></g>
      <g className="lineup__one"><Person x={340} y={62} scale={0.98} skin="tan" hair="hijab" hairColor={NAVY} top="#fff" lace={CORAL} face="smile" rating={5} item="tablet" /></g>
    </svg>
  );
}

export function HeroStudent({ className }) {
  return (
    <svg className={className} viewBox="-30 0 230 300" aria-hidden="true">
      <Person y={6} skin="brown" hair="curly" top={YELLOW} lace={BLUE} face="grin" rating={5} item="phone" />
    </svg>
  );
}
