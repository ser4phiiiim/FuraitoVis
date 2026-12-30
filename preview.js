// A small 3D view of the cosmetics: a mannequin and boxes, painted back to front on a canvas.
const COSMETIC_INFO={galaxy:["Галактика","Neko Plus"],visor:["Нэко-визор","Neko Plus"],neko:["Крылья Нэко","Neko Plus"],
  dragon:["Корона дракона","Платная"],phoenix:["Крылья феникса","Платная"],drake:["Дракончик","Платная"]};
// The head of the models starts at its neck; the game draws it at this height.
const ON_HEAD={galaxy:1,visor:1,dragon:1};
const BODY=[[-.25,1.5,-.25,.25,2,.25,0x4a4e5a],[-.25,.75,-.125,.25,1.5,.125,0x33363f],[-.5,.75,-.125,-.25,1.5,.125,0x3b3f4a],
  [.25,.75,-.125,.5,1.5,.125,0x3b3f4a],[-.25,0,-.125,-.005,.75,.125,0x262831],[.005,0,-.125,.25,.75,.125,0x262831],
  [-.16,1.69,.25,-.06,1.75,.255,0x101014],[.06,1.69,.25,.16,1.75,.255,0x101014]];
const FACES=[[[0,1,3,2],[-1,0,0]],[[4,6,7,5],[1,0,0]],[[0,4,5,1],[0,-1,0]],[[2,3,7,6],[0,1,0]],[[0,2,6,4],[0,0,-1]],[[1,5,7,3],[0,0,1]]];
function cosmeticView(canvas,ids){
  const g=canvas.getContext("2d"),boxes=[...BODY];
  for(const id of ids)for(const b of MODELS[id])boxes.push(ON_HEAD[id]?[b[0],b[1]+1.5,b[2],b[3],b[4]+1.5,b[5],b[6]]:b);
  let yaw=ids.some(i=>i==="neko"||i==="phoenix")?2.6:ids.includes("drake")?-.6:.55,drag=null,idle=true;
  canvas.onpointerdown=e=>{drag=e.clientX;idle=false;canvas.setPointerCapture(e.pointerId)};
  canvas.onpointermove=e=>{if(drag!==null){yaw+=(e.clientX-drag)/70;drag=e.clientX;paint()}};
  canvas.onpointerup=canvas.onpointercancel=()=>drag=null;
  function paint(){
    const w=canvas.width,h=canvas.height,k=h/2.75,tilt=.22,cos=Math.cos(yaw),sin=Math.sin(yaw),faces=[];
    const view=(x,y,z)=>{const rx=x*cos+z*sin,rz=z*cos-x*sin,ry=y-1.2;
      return [w/2+rx*k,h/2-(ry*Math.cos(tilt)-rz*Math.sin(tilt))*k,rz*Math.cos(tilt)+ry*Math.sin(tilt)]};
    for(const [x1,y1,z1,x2,y2,z2,color] of boxes){
      const p=[];for(const x of [x1,x2])for(const y of [y1,y2])for(const z of [z1,z2])p.push(view(x,y,z));
      for(const [corners,[nx,ny,nz]] of FACES){
        const front=(nz*cos-nx*sin)*Math.cos(tilt)+ny*Math.sin(tilt);
        if(front<=0)continue;
        const light=ny>0?1.1:.55+.45*front;
        faces.push({points:corners.map(i=>p[i]),depth:corners.reduce((s,i)=>s+p[i][2],0)/4,
          fill:`rgb(${[16,8,0].map(s=>Math.min(255,(color>>s&255)*light)|0)})`});
      }
    }
    g.clearRect(0,0,w,h);
    for(const f of faces.sort((a,b)=>a.depth-b.depth)){
      g.beginPath();f.points.forEach((q,i)=>i?g.lineTo(q[0],q[1]):g.moveTo(q[0],q[1]));g.closePath();
      g.fillStyle=g.strokeStyle=f.fill;g.lineWidth=.6;g.fill();g.stroke();
    }
  }
  paint();
  if(matchMedia("(prefers-reduced-motion:reduce)").matches)return;
  let last=0;
  const spin=t=>{if(!canvas.isConnected)return;if(idle&&t-last>33){yaw+=.015;paint();last=t}requestAnimationFrame(spin)};
  requestAnimationFrame(spin);
}
// One card with a turning preview and the name under it.
function cosmeticCard(id){
  const [name,kind]=COSMETIC_INFO[id],box=document.createElement("figure"),c=document.createElement("canvas"),t=document.createElement("figcaption"),s=document.createElement("small");
  box.className="look";c.width=300;c.height=360;c.setAttribute("aria-label",name+", предпросмотр, можно крутить");
  t.textContent=name;s.textContent=kind;t.append(s);box.append(c,t);
  cosmeticView(c,[id]);return box;
}
