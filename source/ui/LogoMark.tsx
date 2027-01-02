import mark from "./assets/spectradown.png";
export function LogoMark({ size = 22 }: {size?:number;glass?:"white"|"indigo"}) {
  return <img className="logo-mark" src={mark} width={size} height={size} alt="" draggable={false}/>;
}
export function BrandTile({size=28}:{size?:number}) {
  return <span className="spectra-brand-tile" style={{width:size,height:size,borderRadius:size*.25}}><LogoMark size={size}/></span>;
}
