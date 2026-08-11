(()=>{var Uo=0,ha=1,No=2;var ds=1,Fo=2,Pi=3,bn=0,Nt=1,qt=2,Yt=0,Tn=1,fs=2,ua=3,da=4,Oo=5;var On=100,Bo=101,zo=102,Vo=103,ko=104,Go=200,Ho=201,Wo=202,Xo=203,Qs=204,js=205,qo=206,Yo=207,Zo=208,Jo=209,$o=210,Ko=211,Qo=212,jo=213,el=214,er=0,tr=1,nr=2,ni=3,ir=4,sr=5,rr=6,ar=7,fa=0,tl=1,nl=2,jt=0,pa=1,ma=2,ga=3,_a=4,xa=5,va=6,ya=7;var Ma=300,Wn=301,ri=302,Lr=303,Dr=304,ps=306,or=1e3,cn=1001,lr=1002,Mt=1003,il=1004;var ms=1005;var bt=1006,Ur=1007;var Xn=1008;var Ht=1009,Sa=1010,ba=1011,Ii=1012,Nr=1013,en=1014,tn=1015,It=1016,Fr=1017,Or=1018,Li=1020,Ta=35902,Ea=35899,Aa=1021,wa=1022,Zt=1023,un=1026,qn=1027,Ca=1028,Br=1029,Yn=1030,zr=1031;var Vr=1033,gs=33776,_s=33777,xs=33778,vs=33779,kr=35840,Gr=35841,Hr=35842,Wr=35843,Xr=36196,qr=37492,Yr=37496,Zr=37488,Jr=37489,ys=37490,$r=37491,Kr=37808,Qr=37809,jr=37810,e0=37811,t0=37812,n0=37813,i0=37814,s0=37815,r0=37816,a0=37817,o0=37818,l0=37819,c0=37820,h0=37821,u0=36492,d0=36494,f0=36495,p0=36283,m0=36284,Ms=36285,g0=36286;var Wi=2300,cr=2301,Ks=2302,ta=2303,na=2400,ia=2401,sa=2402;var sl=3200;var Ra=0,rl=1,An="",Dt="srgb",Xi="srgb-linear",qi="linear",qe="srgb";var ei=7680;var ra=519,al=512,ol=513,ll=514,_0=515,cl=516,hl=517,x0=518,ul=519,aa=35044;var Pa="300 es",Qt=2e3,Yi=2001;function tc(i){for(let e=i.length-1;e>=0;--e)if(i[e]>=65535)return!0;return!1}function nc(i){return ArrayBuffer.isView(i)&&!(i instanceof DataView)}function Zi(i){return document.createElementNS("http://www.w3.org/1999/xhtml",i)}function dl(){let i=Zi("canvas");return i.style.display="block",i}var po={},Ei=null;function Ia(...i){let e="THREE."+i.shift();Ei?Ei("log",e,...i):console.log(e,...i)}function fl(i){let e=i[0];if(typeof e=="string"&&e.startsWith("TSL:")){let t=i[1];t&&t.isStackTrace?i[0]+=" "+t.getLocation():i[1]='Stack trace not available. Enable "THREE.Node.captureStackTrace" to capture stack traces.'}return i}function we(...i){i=fl(i);let e="THREE."+i.shift();if(Ei)Ei("warn",e,...i);else{let t=i[0];t&&t.isStackTrace?console.warn(t.getError(e)):console.warn(e,...i)}}function Ce(...i){i=fl(i);let e="THREE."+i.shift();if(Ei)Ei("error",e,...i);else{let t=i[0];t&&t.isStackTrace?console.error(t.getError(e)):console.error(e,...i)}}function ti(...i){let e=i.join(" ");e in po||(po[e]=!0,we(...i))}function pl(i,e,t){return new Promise(function(n,s){function r(){switch(i.clientWaitSync(e,i.SYNC_FLUSH_COMMANDS_BIT,0)){case i.WAIT_FAILED:s();break;case i.TIMEOUT_EXPIRED:setTimeout(r,t);break;default:n()}}setTimeout(r,t)})}var ml={[er]:tr,[nr]:rr,[ir]:ar,[ni]:sr,[tr]:er,[rr]:nr,[ar]:ir,[sr]:ni},dn=class{addEventListener(e,t){this._listeners===void 0&&(this._listeners={});let n=this._listeners;n[e]===void 0&&(n[e]=[]),n[e].indexOf(t)===-1&&n[e].push(t)}hasEventListener(e,t){let n=this._listeners;return n===void 0?!1:n[e]!==void 0&&n[e].indexOf(t)!==-1}removeEventListener(e,t){let n=this._listeners;if(n===void 0)return;let s=n[e];if(s!==void 0){let r=s.indexOf(t);r!==-1&&s.splice(r,1)}}dispatchEvent(e){let t=this._listeners;if(t===void 0)return;let n=t[e.type];if(n!==void 0){e.target=this;let s=n.slice(0);for(let r=0,a=s.length;r<a;r++)s[r].call(this,e);e.target=null}}},wt=["00","01","02","03","04","05","06","07","08","09","0a","0b","0c","0d","0e","0f","10","11","12","13","14","15","16","17","18","19","1a","1b","1c","1d","1e","1f","20","21","22","23","24","25","26","27","28","29","2a","2b","2c","2d","2e","2f","30","31","32","33","34","35","36","37","38","39","3a","3b","3c","3d","3e","3f","40","41","42","43","44","45","46","47","48","49","4a","4b","4c","4d","4e","4f","50","51","52","53","54","55","56","57","58","59","5a","5b","5c","5d","5e","5f","60","61","62","63","64","65","66","67","68","69","6a","6b","6c","6d","6e","6f","70","71","72","73","74","75","76","77","78","79","7a","7b","7c","7d","7e","7f","80","81","82","83","84","85","86","87","88","89","8a","8b","8c","8d","8e","8f","90","91","92","93","94","95","96","97","98","99","9a","9b","9c","9d","9e","9f","a0","a1","a2","a3","a4","a5","a6","a7","a8","a9","aa","ab","ac","ad","ae","af","b0","b1","b2","b3","b4","b5","b6","b7","b8","b9","ba","bb","bc","bd","be","bf","c0","c1","c2","c3","c4","c5","c6","c7","c8","c9","ca","cb","cc","cd","ce","cf","d0","d1","d2","d3","d4","d5","d6","d7","d8","d9","da","db","dc","dd","de","df","e0","e1","e2","e3","e4","e5","e6","e7","e8","e9","ea","eb","ec","ed","ee","ef","f0","f1","f2","f3","f4","f5","f6","f7","f8","f9","fa","fb","fc","fd","fe","ff"];var L0=Math.PI/180,hr=180/Math.PI;function Ss(){let i=Math.random()*4294967295|0,e=Math.random()*4294967295|0,t=Math.random()*4294967295|0,n=Math.random()*4294967295|0;return(wt[i&255]+wt[i>>8&255]+wt[i>>16&255]+wt[i>>24&255]+"-"+wt[e&255]+wt[e>>8&255]+"-"+wt[e>>16&15|64]+wt[e>>24&255]+"-"+wt[t&63|128]+wt[t>>8&255]+"-"+wt[t>>16&255]+wt[t>>24&255]+wt[n&255]+wt[n>>8&255]+wt[n>>16&255]+wt[n>>24&255]).toLowerCase()}function Ve(i,e,t){return Math.max(e,Math.min(t,i))}function ic(i,e){return(i%e+e)%e}function D0(i,e,t){return(1-t)*i+t*e}function zi(i,e){switch(e.constructor){case Float32Array:return i;case Uint32Array:return i/4294967295;case Uint16Array:return i/65535;case Uint8Array:return i/255;case Int32Array:return Math.max(i/2147483647,-1);case Int16Array:return Math.max(i/32767,-1);case Int8Array:return Math.max(i/127,-1);default:throw new Error("THREE.MathUtils: Invalid component type.")}}function Ot(i,e){switch(e.constructor){case Float32Array:return i;case Uint32Array:return Math.round(i*4294967295);case Uint16Array:return Math.round(i*65535);case Uint8Array:return Math.round(i*255);case Int32Array:return Math.round(i*2147483647);case Int16Array:return Math.round(i*32767);case Int8Array:return Math.round(i*127);default:throw new Error("THREE.MathUtils: Invalid component type.")}}var Fa=class Fa{constructor(e=0,t=0){this.x=e,this.y=t}get width(){return this.x}set width(e){this.x=e}get height(){return this.y}set height(e){this.y=e}set(e,t){return this.x=e,this.y=t,this}setScalar(e){return this.x=e,this.y=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;default:throw new Error("THREE.Vector2: index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;default:throw new Error("THREE.Vector2: index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y)}copy(e){return this.x=e.x,this.y=e.y,this}add(e){return this.x+=e.x,this.y+=e.y,this}addScalar(e){return this.x+=e,this.y+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this}subScalar(e){return this.x-=e,this.y-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this}multiply(e){return this.x*=e.x,this.y*=e.y,this}multiplyScalar(e){return this.x*=e,this.y*=e,this}divide(e){return this.x/=e.x,this.y/=e.y,this}divideScalar(e){return this.multiplyScalar(1/e)}applyMatrix3(e){let t=this.x,n=this.y,s=e.elements;return this.x=s[0]*t+s[3]*n+s[6],this.y=s[1]*t+s[4]*n+s[7],this}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this}clamp(e,t){return this.x=Ve(this.x,e.x,t.x),this.y=Ve(this.y,e.y,t.y),this}clampScalar(e,t){return this.x=Ve(this.x,e,t),this.y=Ve(this.y,e,t),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Ve(n,e,t))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this}negate(){return this.x=-this.x,this.y=-this.y,this}dot(e){return this.x*e.x+this.y*e.y}cross(e){return this.x*e.y-this.y*e.x}lengthSq(){return this.x*this.x+this.y*this.y}length(){return Math.sqrt(this.x*this.x+this.y*this.y)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)}normalize(){return this.divideScalar(this.length()||1)}angle(){return Math.atan2(-this.y,-this.x)+Math.PI}angleTo(e){let t=Math.sqrt(this.lengthSq()*e.lengthSq());if(t===0)return Math.PI/2;let n=this.dot(e)/t;return Math.acos(Ve(n,-1,1))}distanceTo(e){return Math.sqrt(this.distanceToSquared(e))}distanceToSquared(e){let t=this.x-e.x,n=this.y-e.y;return t*t+n*n}manhattanDistanceTo(e){return Math.abs(this.x-e.x)+Math.abs(this.y-e.y)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this}equals(e){return e.x===this.x&&e.y===this.y}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this}rotateAround(e,t){let n=Math.cos(t),s=Math.sin(t),r=this.x-e.x,a=this.y-e.y;return this.x=r*n-a*s+e.x,this.y=r*s+a*n+e.y,this}random(){return this.x=Math.random(),this.y=Math.random(),this}*[Symbol.iterator](){yield this.x,yield this.y}};Fa.prototype.isVector2=!0;var Re=Fa,fn=class{constructor(e=0,t=0,n=0,s=1){this.isQuaternion=!0,this._x=e,this._y=t,this._z=n,this._w=s}static slerpFlat(e,t,n,s,r,a,o){let c=n[s+0],l=n[s+1],u=n[s+2],f=n[s+3],h=r[a+0],g=r[a+1],_=r[a+2],M=r[a+3];if(f!==M||c!==h||l!==g||u!==_){let m=c*h+l*g+u*_+f*M;m<0&&(h=-h,g=-g,_=-_,M=-M,m=-m);let d=1-o;if(m<.9995){let A=Math.acos(m),C=Math.sin(A);d=Math.sin(d*A)/C,o=Math.sin(o*A)/C,c=c*d+h*o,l=l*d+g*o,u=u*d+_*o,f=f*d+M*o}else{c=c*d+h*o,l=l*d+g*o,u=u*d+_*o,f=f*d+M*o;let A=1/Math.sqrt(c*c+l*l+u*u+f*f);c*=A,l*=A,u*=A,f*=A}}e[t]=c,e[t+1]=l,e[t+2]=u,e[t+3]=f}static multiplyQuaternionsFlat(e,t,n,s,r,a){let o=n[s],c=n[s+1],l=n[s+2],u=n[s+3],f=r[a],h=r[a+1],g=r[a+2],_=r[a+3];return e[t]=o*_+u*f+c*g-l*h,e[t+1]=c*_+u*h+l*f-o*g,e[t+2]=l*_+u*g+o*h-c*f,e[t+3]=u*_-o*f-c*h-l*g,e}get x(){return this._x}set x(e){this._x=e,this._onChangeCallback()}get y(){return this._y}set y(e){this._y=e,this._onChangeCallback()}get z(){return this._z}set z(e){this._z=e,this._onChangeCallback()}get w(){return this._w}set w(e){this._w=e,this._onChangeCallback()}set(e,t,n,s){return this._x=e,this._y=t,this._z=n,this._w=s,this._onChangeCallback(),this}clone(){return new this.constructor(this._x,this._y,this._z,this._w)}copy(e){return this._x=e.x,this._y=e.y,this._z=e.z,this._w=e.w,this._onChangeCallback(),this}setFromEuler(e,t=!0){let n=e._x,s=e._y,r=e._z,a=e._order,o=Math.cos,c=Math.sin,l=o(n/2),u=o(s/2),f=o(r/2),h=c(n/2),g=c(s/2),_=c(r/2);switch(a){case"XYZ":this._x=h*u*f+l*g*_,this._y=l*g*f-h*u*_,this._z=l*u*_+h*g*f,this._w=l*u*f-h*g*_;break;case"YXZ":this._x=h*u*f+l*g*_,this._y=l*g*f-h*u*_,this._z=l*u*_-h*g*f,this._w=l*u*f+h*g*_;break;case"ZXY":this._x=h*u*f-l*g*_,this._y=l*g*f+h*u*_,this._z=l*u*_+h*g*f,this._w=l*u*f-h*g*_;break;case"ZYX":this._x=h*u*f-l*g*_,this._y=l*g*f+h*u*_,this._z=l*u*_-h*g*f,this._w=l*u*f+h*g*_;break;case"YZX":this._x=h*u*f+l*g*_,this._y=l*g*f+h*u*_,this._z=l*u*_-h*g*f,this._w=l*u*f-h*g*_;break;case"XZY":this._x=h*u*f-l*g*_,this._y=l*g*f-h*u*_,this._z=l*u*_+h*g*f,this._w=l*u*f+h*g*_;break;default:we("Quaternion: .setFromEuler() encountered an unknown order: "+a)}return t===!0&&this._onChangeCallback(),this}setFromAxisAngle(e,t){let n=t/2,s=Math.sin(n);return this._x=e.x*s,this._y=e.y*s,this._z=e.z*s,this._w=Math.cos(n),this._onChangeCallback(),this}setFromRotationMatrix(e){let t=e.elements,n=t[0],s=t[4],r=t[8],a=t[1],o=t[5],c=t[9],l=t[2],u=t[6],f=t[10],h=n+o+f;if(h>0){let g=.5/Math.sqrt(h+1);this._w=.25/g,this._x=(u-c)*g,this._y=(r-l)*g,this._z=(a-s)*g}else if(n>o&&n>f){let g=2*Math.sqrt(1+n-o-f);this._w=(u-c)/g,this._x=.25*g,this._y=(s+a)/g,this._z=(r+l)/g}else if(o>f){let g=2*Math.sqrt(1+o-n-f);this._w=(r-l)/g,this._x=(s+a)/g,this._y=.25*g,this._z=(c+u)/g}else{let g=2*Math.sqrt(1+f-n-o);this._w=(a-s)/g,this._x=(r+l)/g,this._y=(c+u)/g,this._z=.25*g}return this._onChangeCallback(),this}setFromUnitVectors(e,t){let n=e.dot(t)+1;return n<1e-8?(n=0,Math.abs(e.x)>Math.abs(e.z)?(this._x=-e.y,this._y=e.x,this._z=0,this._w=n):(this._x=0,this._y=-e.z,this._z=e.y,this._w=n)):(this._x=e.y*t.z-e.z*t.y,this._y=e.z*t.x-e.x*t.z,this._z=e.x*t.y-e.y*t.x,this._w=n),this.normalize()}angleTo(e){return 2*Math.acos(Math.abs(Ve(this.dot(e),-1,1)))}rotateTowards(e,t){let n=this.angleTo(e);if(n===0)return this;let s=Math.min(1,t/n);return this.slerp(e,s),this}identity(){return this.set(0,0,0,1)}invert(){return this.conjugate()}conjugate(){return this._x*=-1,this._y*=-1,this._z*=-1,this._onChangeCallback(),this}dot(e){return this._x*e._x+this._y*e._y+this._z*e._z+this._w*e._w}lengthSq(){return this._x*this._x+this._y*this._y+this._z*this._z+this._w*this._w}length(){return Math.sqrt(this._x*this._x+this._y*this._y+this._z*this._z+this._w*this._w)}normalize(){let e=this.length();return e===0?(this._x=0,this._y=0,this._z=0,this._w=1):(e=1/e,this._x=this._x*e,this._y=this._y*e,this._z=this._z*e,this._w=this._w*e),this._onChangeCallback(),this}multiply(e){return this.multiplyQuaternions(this,e)}premultiply(e){return this.multiplyQuaternions(e,this)}multiplyQuaternions(e,t){let n=e._x,s=e._y,r=e._z,a=e._w,o=t._x,c=t._y,l=t._z,u=t._w;return this._x=n*u+a*o+s*l-r*c,this._y=s*u+a*c+r*o-n*l,this._z=r*u+a*l+n*c-s*o,this._w=a*u-n*o-s*c-r*l,this._onChangeCallback(),this}slerp(e,t){let n=e._x,s=e._y,r=e._z,a=e._w,o=this.dot(e);o<0&&(n=-n,s=-s,r=-r,a=-a,o=-o);let c=1-t;if(o<.9995){let l=Math.acos(o),u=Math.sin(l);c=Math.sin(c*l)/u,t=Math.sin(t*l)/u,this._x=this._x*c+n*t,this._y=this._y*c+s*t,this._z=this._z*c+r*t,this._w=this._w*c+a*t,this._onChangeCallback()}else this._x=this._x*c+n*t,this._y=this._y*c+s*t,this._z=this._z*c+r*t,this._w=this._w*c+a*t,this.normalize();return this}slerpQuaternions(e,t,n){return this.copy(e).slerp(t,n)}random(){let e=2*Math.PI*Math.random(),t=2*Math.PI*Math.random(),n=Math.random(),s=Math.sqrt(1-n),r=Math.sqrt(n);return this.set(s*Math.sin(e),s*Math.cos(e),r*Math.sin(t),r*Math.cos(t))}equals(e){return e._x===this._x&&e._y===this._y&&e._z===this._z&&e._w===this._w}fromArray(e,t=0){return this._x=e[t],this._y=e[t+1],this._z=e[t+2],this._w=e[t+3],this._onChangeCallback(),this}toArray(e=[],t=0){return e[t]=this._x,e[t+1]=this._y,e[t+2]=this._z,e[t+3]=this._w,e}fromBufferAttribute(e,t){return this._x=e.getX(t),this._y=e.getY(t),this._z=e.getZ(t),this._w=e.getW(t),this._onChangeCallback(),this}toJSON(){return this.toArray()}_onChange(e){return this._onChangeCallback=e,this}_onChangeCallback(){}*[Symbol.iterator](){yield this._x,yield this._y,yield this._z,yield this._w}},Oa=class Oa{constructor(e=0,t=0,n=0){this.x=e,this.y=t,this.z=n}set(e,t,n){return n===void 0&&(n=this.z),this.x=e,this.y=t,this.z=n,this}setScalar(e){return this.x=e,this.y=e,this.z=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setZ(e){return this.z=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;case 2:this.z=t;break;default:throw new Error("THREE.Vector3: index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;case 2:return this.z;default:throw new Error("THREE.Vector3: index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y,this.z)}copy(e){return this.x=e.x,this.y=e.y,this.z=e.z,this}add(e){return this.x+=e.x,this.y+=e.y,this.z+=e.z,this}addScalar(e){return this.x+=e,this.y+=e,this.z+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this.z=e.z+t.z,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this.z+=e.z*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this.z-=e.z,this}subScalar(e){return this.x-=e,this.y-=e,this.z-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this.z=e.z-t.z,this}multiply(e){return this.x*=e.x,this.y*=e.y,this.z*=e.z,this}multiplyScalar(e){return this.x*=e,this.y*=e,this.z*=e,this}multiplyVectors(e,t){return this.x=e.x*t.x,this.y=e.y*t.y,this.z=e.z*t.z,this}applyEuler(e){return this.applyQuaternion(mo.setFromEuler(e))}applyAxisAngle(e,t){return this.applyQuaternion(mo.setFromAxisAngle(e,t))}applyMatrix3(e){let t=this.x,n=this.y,s=this.z,r=e.elements;return this.x=r[0]*t+r[3]*n+r[6]*s,this.y=r[1]*t+r[4]*n+r[7]*s,this.z=r[2]*t+r[5]*n+r[8]*s,this}applyNormalMatrix(e){return this.applyMatrix3(e).normalize()}applyMatrix4(e){let t=this.x,n=this.y,s=this.z,r=e.elements,a=1/(r[3]*t+r[7]*n+r[11]*s+r[15]);return this.x=(r[0]*t+r[4]*n+r[8]*s+r[12])*a,this.y=(r[1]*t+r[5]*n+r[9]*s+r[13])*a,this.z=(r[2]*t+r[6]*n+r[10]*s+r[14])*a,this}applyQuaternion(e){let t=this.x,n=this.y,s=this.z,r=e.x,a=e.y,o=e.z,c=e.w,l=2*(a*s-o*n),u=2*(o*t-r*s),f=2*(r*n-a*t);return this.x=t+c*l+a*f-o*u,this.y=n+c*u+o*l-r*f,this.z=s+c*f+r*u-a*l,this}project(e){return this.applyMatrix4(e.matrixWorldInverse).applyMatrix4(e.projectionMatrix)}unproject(e){return this.applyMatrix4(e.projectionMatrixInverse).applyMatrix4(e.matrixWorld)}transformDirection(e){let t=this.x,n=this.y,s=this.z,r=e.elements;return this.x=r[0]*t+r[4]*n+r[8]*s,this.y=r[1]*t+r[5]*n+r[9]*s,this.z=r[2]*t+r[6]*n+r[10]*s,this.normalize()}divide(e){return this.x/=e.x,this.y/=e.y,this.z/=e.z,this}divideScalar(e){return this.multiplyScalar(1/e)}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this.z=Math.min(this.z,e.z),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this.z=Math.max(this.z,e.z),this}clamp(e,t){return this.x=Ve(this.x,e.x,t.x),this.y=Ve(this.y,e.y,t.y),this.z=Ve(this.z,e.z,t.z),this}clampScalar(e,t){return this.x=Ve(this.x,e,t),this.y=Ve(this.y,e,t),this.z=Ve(this.z,e,t),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Ve(n,e,t))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this.z=Math.floor(this.z),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this.z=Math.ceil(this.z),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this.z=Math.round(this.z),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this.z=Math.trunc(this.z),this}negate(){return this.x=-this.x,this.y=-this.y,this.z=-this.z,this}dot(e){return this.x*e.x+this.y*e.y+this.z*e.z}lengthSq(){return this.x*this.x+this.y*this.y+this.z*this.z}length(){return Math.sqrt(this.x*this.x+this.y*this.y+this.z*this.z)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)+Math.abs(this.z)}normalize(){return this.divideScalar(this.length()||1)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this.z+=(e.z-this.z)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this.z=e.z+(t.z-e.z)*n,this}cross(e){return this.crossVectors(this,e)}crossVectors(e,t){let n=e.x,s=e.y,r=e.z,a=t.x,o=t.y,c=t.z;return this.x=s*c-r*o,this.y=r*a-n*c,this.z=n*o-s*a,this}projectOnVector(e){let t=e.lengthSq();if(t===0)return this.set(0,0,0);let n=e.dot(this)/t;return this.copy(e).multiplyScalar(n)}projectOnPlane(e){return U0.copy(this).projectOnVector(e),this.sub(U0)}reflect(e){return this.sub(U0.copy(e).multiplyScalar(2*this.dot(e)))}angleTo(e){let t=Math.sqrt(this.lengthSq()*e.lengthSq());if(t===0)return Math.PI/2;let n=this.dot(e)/t;return Math.acos(Ve(n,-1,1))}distanceTo(e){return Math.sqrt(this.distanceToSquared(e))}distanceToSquared(e){let t=this.x-e.x,n=this.y-e.y,s=this.z-e.z;return t*t+n*n+s*s}manhattanDistanceTo(e){return Math.abs(this.x-e.x)+Math.abs(this.y-e.y)+Math.abs(this.z-e.z)}setFromSpherical(e){return this.setFromSphericalCoords(e.radius,e.phi,e.theta)}setFromSphericalCoords(e,t,n){let s=Math.sin(t)*e;return this.x=s*Math.sin(n),this.y=Math.cos(t)*e,this.z=s*Math.cos(n),this}setFromCylindrical(e){return this.setFromCylindricalCoords(e.radius,e.theta,e.y)}setFromCylindricalCoords(e,t,n){return this.x=e*Math.sin(t),this.y=n,this.z=e*Math.cos(t),this}setFromMatrixPosition(e){let t=e.elements;return this.x=t[12],this.y=t[13],this.z=t[14],this}setFromMatrixScale(e){let t=this.setFromMatrixColumn(e,0).length(),n=this.setFromMatrixColumn(e,1).length(),s=this.setFromMatrixColumn(e,2).length();return this.x=t,this.y=n,this.z=s,this}setFromMatrixColumn(e,t){return this.fromArray(e.elements,t*4)}setFromMatrix3Column(e,t){return this.fromArray(e.elements,t*3)}setFromEuler(e){return this.x=e._x,this.y=e._y,this.z=e._z,this}setFromColor(e){return this.x=e.r,this.y=e.g,this.z=e.b,this}equals(e){return e.x===this.x&&e.y===this.y&&e.z===this.z}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this.z=e[t+2],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e[t+2]=this.z,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this.z=e.getZ(t),this}random(){return this.x=Math.random(),this.y=Math.random(),this.z=Math.random(),this}randomDirection(){let e=Math.random()*Math.PI*2,t=Math.random()*2-1,n=Math.sqrt(1-t*t);return this.x=n*Math.cos(e),this.y=t,this.z=n*Math.sin(e),this}*[Symbol.iterator](){yield this.x,yield this.y,yield this.z}};Oa.prototype.isVector3=!0;var N=Oa,U0=new N,mo=new fn,Ba=class Ba{constructor(e,t,n,s,r,a,o,c,l){this.elements=[1,0,0,0,1,0,0,0,1],e!==void 0&&this.set(e,t,n,s,r,a,o,c,l)}set(e,t,n,s,r,a,o,c,l){let u=this.elements;return u[0]=e,u[1]=s,u[2]=o,u[3]=t,u[4]=r,u[5]=c,u[6]=n,u[7]=a,u[8]=l,this}identity(){return this.set(1,0,0,0,1,0,0,0,1),this}copy(e){let t=this.elements,n=e.elements;return t[0]=n[0],t[1]=n[1],t[2]=n[2],t[3]=n[3],t[4]=n[4],t[5]=n[5],t[6]=n[6],t[7]=n[7],t[8]=n[8],this}extractBasis(e,t,n){return e.setFromMatrix3Column(this,0),t.setFromMatrix3Column(this,1),n.setFromMatrix3Column(this,2),this}setFromMatrix4(e){let t=e.elements;return this.set(t[0],t[4],t[8],t[1],t[5],t[9],t[2],t[6],t[10]),this}multiply(e){return this.multiplyMatrices(this,e)}premultiply(e){return this.multiplyMatrices(e,this)}multiplyMatrices(e,t){let n=e.elements,s=t.elements,r=this.elements,a=n[0],o=n[3],c=n[6],l=n[1],u=n[4],f=n[7],h=n[2],g=n[5],_=n[8],M=s[0],m=s[3],d=s[6],A=s[1],C=s[4],y=s[7],E=s[2],b=s[5],w=s[8];return r[0]=a*M+o*A+c*E,r[3]=a*m+o*C+c*b,r[6]=a*d+o*y+c*w,r[1]=l*M+u*A+f*E,r[4]=l*m+u*C+f*b,r[7]=l*d+u*y+f*w,r[2]=h*M+g*A+_*E,r[5]=h*m+g*C+_*b,r[8]=h*d+g*y+_*w,this}multiplyScalar(e){let t=this.elements;return t[0]*=e,t[3]*=e,t[6]*=e,t[1]*=e,t[4]*=e,t[7]*=e,t[2]*=e,t[5]*=e,t[8]*=e,this}determinant(){let e=this.elements,t=e[0],n=e[1],s=e[2],r=e[3],a=e[4],o=e[5],c=e[6],l=e[7],u=e[8];return t*a*u-t*o*l-n*r*u+n*o*c+s*r*l-s*a*c}invert(){let e=this.elements,t=e[0],n=e[1],s=e[2],r=e[3],a=e[4],o=e[5],c=e[6],l=e[7],u=e[8],f=u*a-o*l,h=o*c-u*r,g=l*r-a*c,_=t*f+n*h+s*g;if(_===0)return this.set(0,0,0,0,0,0,0,0,0);let M=1/_;return e[0]=f*M,e[1]=(s*l-u*n)*M,e[2]=(o*n-s*a)*M,e[3]=h*M,e[4]=(u*t-s*c)*M,e[5]=(s*r-o*t)*M,e[6]=g*M,e[7]=(n*c-l*t)*M,e[8]=(a*t-n*r)*M,this}transpose(){let e,t=this.elements;return e=t[1],t[1]=t[3],t[3]=e,e=t[2],t[2]=t[6],t[6]=e,e=t[5],t[5]=t[7],t[7]=e,this}getNormalMatrix(e){return this.setFromMatrix4(e).invert().transpose()}transposeIntoArray(e){let t=this.elements;return e[0]=t[0],e[1]=t[3],e[2]=t[6],e[3]=t[1],e[4]=t[4],e[5]=t[7],e[6]=t[2],e[7]=t[5],e[8]=t[8],this}setUvTransform(e,t,n,s,r,a,o){let c=Math.cos(r),l=Math.sin(r);return this.set(n*c,n*l,-n*(c*a+l*o)+a+e,-s*l,s*c,-s*(-l*a+c*o)+o+t,0,0,1),this}scale(e,t){return ti("Matrix3: .scale() is deprecated. Use .makeScale() instead."),this.premultiply(N0.makeScale(e,t)),this}rotate(e){return ti("Matrix3: .rotate() is deprecated. Use .makeRotation() instead."),this.premultiply(N0.makeRotation(-e)),this}translate(e,t){return ti("Matrix3: .translate() is deprecated. Use .makeTranslation() instead."),this.premultiply(N0.makeTranslation(e,t)),this}makeTranslation(e,t){return e.isVector2?this.set(1,0,e.x,0,1,e.y,0,0,1):this.set(1,0,e,0,1,t,0,0,1),this}makeRotation(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,-n,0,n,t,0,0,0,1),this}makeScale(e,t){return this.set(e,0,0,0,t,0,0,0,1),this}equals(e){let t=this.elements,n=e.elements;for(let s=0;s<9;s++)if(t[s]!==n[s])return!1;return!0}fromArray(e,t=0){for(let n=0;n<9;n++)this.elements[n]=e[n+t];return this}toArray(e=[],t=0){let n=this.elements;return e[t]=n[0],e[t+1]=n[1],e[t+2]=n[2],e[t+3]=n[3],e[t+4]=n[4],e[t+5]=n[5],e[t+6]=n[6],e[t+7]=n[7],e[t+8]=n[8],e}clone(){return new this.constructor().fromArray(this.elements)}};Ba.prototype.isMatrix3=!0;var Ie=Ba,N0=new Ie,go=new Ie().set(.4123908,.3575843,.1804808,.212639,.7151687,.0721923,.0193308,.1191948,.9505322),_o=new Ie().set(3.2409699,-1.5373832,-.4986108,-.9692436,1.8759675,.0415551,.0556301,-.203977,1.0569715);function sc(){let i={enabled:!0,workingColorSpace:Xi,spaces:{},convert:function(s,r,a){return this.enabled===!1||r===a||!r||!a||(this.spaces[r].transfer===qe&&(s.r=Sn(s.r),s.g=Sn(s.g),s.b=Sn(s.b)),this.spaces[r].primaries!==this.spaces[a].primaries&&(s.applyMatrix3(this.spaces[r].toXYZ),s.applyMatrix3(this.spaces[a].fromXYZ)),this.spaces[a].transfer===qe&&(s.r=Ti(s.r),s.g=Ti(s.g),s.b=Ti(s.b))),s},workingToColorSpace:function(s,r){return this.convert(s,this.workingColorSpace,r)},colorSpaceToWorking:function(s,r){return this.convert(s,r,this.workingColorSpace)},getPrimaries:function(s){return this.spaces[s].primaries},getTransfer:function(s){return s===An?qi:this.spaces[s].transfer},getToneMappingMode:function(s){return this.spaces[s].outputColorSpaceConfig.toneMappingMode||"standard"},getLuminanceCoefficients:function(s,r=this.workingColorSpace){return s.fromArray(this.spaces[r].luminanceCoefficients)},define:function(s){Object.assign(this.spaces,s)},_getMatrix:function(s,r,a){return s.copy(this.spaces[r].toXYZ).multiply(this.spaces[a].fromXYZ)},_getDrawingBufferColorSpace:function(s){return this.spaces[s].outputColorSpaceConfig.drawingBufferColorSpace},_getUnpackColorSpace:function(s=this.workingColorSpace){return this.spaces[s].workingColorSpaceConfig.unpackColorSpace},fromWorkingColorSpace:function(s,r){return ti("ColorManagement: .fromWorkingColorSpace() has been renamed to .workingToColorSpace()."),i.workingToColorSpace(s,r)},toWorkingColorSpace:function(s,r){return ti("ColorManagement: .toWorkingColorSpace() has been renamed to .colorSpaceToWorking()."),i.colorSpaceToWorking(s,r)}},e=[.64,.33,.3,.6,.15,.06],t=[.2126,.7152,.0722],n=[.3127,.329];return i.define({[Xi]:{primaries:e,whitePoint:n,transfer:qi,toXYZ:go,fromXYZ:_o,luminanceCoefficients:t,workingColorSpaceConfig:{unpackColorSpace:Dt},outputColorSpaceConfig:{drawingBufferColorSpace:Dt}},[Dt]:{primaries:e,whitePoint:n,transfer:qe,toXYZ:go,fromXYZ:_o,luminanceCoefficients:t,outputColorSpaceConfig:{drawingBufferColorSpace:Dt}}}),i}var ze=sc();function Sn(i){return i<.04045?i*.0773993808:Math.pow(i*.9478672986+.0521327014,2.4)}function Ti(i){return i<.0031308?i*12.92:1.055*Math.pow(i,.41666)-.055}var di,ur=class{static getDataURL(e,t="image/png"){if(/^data:/i.test(e.src)||typeof HTMLCanvasElement>"u")return e.src;let n;if(e instanceof HTMLCanvasElement)n=e;else{di===void 0&&(di=Zi("canvas")),di.width=e.width,di.height=e.height;let s=di.getContext("2d");e instanceof ImageData?s.putImageData(e,0,0):s.drawImage(e,0,0,e.width,e.height),n=di}return n.toDataURL(t)}static sRGBToLinear(e){if(typeof HTMLImageElement<"u"&&e instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&e instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&e instanceof ImageBitmap){let t=Zi("canvas");t.width=e.width,t.height=e.height;let n=t.getContext("2d");n.drawImage(e,0,0,e.width,e.height);let s=n.getImageData(0,0,e.width,e.height),r=s.data;for(let a=0;a<r.length;a++)r[a]=Sn(r[a]/255)*255;return n.putImageData(s,0,0),t}else if(e.data){let t=e.data.slice(0);for(let n=0;n<t.length;n++)t instanceof Uint8Array||t instanceof Uint8ClampedArray?t[n]=Math.floor(Sn(t[n]/255)*255):t[n]=Sn(t[n]);return{data:t,width:e.width,height:e.height}}else return we("ImageUtils.sRGBToLinear(): Unsupported image type. No color space conversion applied."),e}},rc=0,Ai=class{constructor(e=null){this.isSource=!0,Object.defineProperty(this,"id",{value:rc++}),this.uuid=Ss(),this.data=e,this.dataReady=!0,this.version=0}getSize(e){let t=this.data;return typeof HTMLVideoElement<"u"&&t instanceof HTMLVideoElement?e.set(t.videoWidth,t.videoHeight,0):typeof VideoFrame<"u"&&t instanceof VideoFrame?e.set(t.displayWidth,t.displayHeight,0):t!==null?e.set(t.width,t.height,t.depth||0):e.set(0,0,0),e}set needsUpdate(e){e===!0&&this.version++}toJSON(e){let t=e===void 0||typeof e=="string";if(!t&&e.images[this.uuid]!==void 0)return e.images[this.uuid];let n={uuid:this.uuid,url:""},s=this.data;if(s!==null){let r;if(Array.isArray(s)){r=[];for(let a=0,o=s.length;a<o;a++)s[a].isDataTexture?r.push(F0(s[a].image)):r.push(F0(s[a]))}else r=F0(s);n.url=r}return t||(e.images[this.uuid]=n),n}};function F0(i){return typeof HTMLImageElement<"u"&&i instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&i instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&i instanceof ImageBitmap?ur.getDataURL(i):i.data?{data:Array.from(i.data),width:i.width,height:i.height,type:i.data.constructor.name}:(we("Texture: Unable to serialize Texture."),{})}var ac=0,O0=new N,Ut=class i extends dn{constructor(e=i.DEFAULT_IMAGE,t=i.DEFAULT_MAPPING,n=cn,s=cn,r=bt,a=Xn,o=Zt,c=Ht,l=i.DEFAULT_ANISOTROPY,u=An){super(),this.isTexture=!0,Object.defineProperty(this,"id",{value:ac++}),this.uuid=Ss(),this.name="",this.source=new Ai(e),this.mipmaps=[],this.mapping=t,this.channel=0,this.wrapS=n,this.wrapT=s,this.magFilter=r,this.minFilter=a,this.anisotropy=l,this.format=o,this.internalFormat=null,this.type=c,this.offset=new Re(0,0),this.repeat=new Re(1,1),this.center=new Re(0,0),this.rotation=0,this.matrixAutoUpdate=!0,this.matrix=new Ie,this.generateMipmaps=!0,this.premultiplyAlpha=!1,this.flipY=!0,this.unpackAlignment=4,this.colorSpace=u,this.userData={},this.updateRanges=[],this.version=0,this.onUpdate=null,this.renderTarget=null,this.isRenderTargetTexture=!1,this.isArrayTexture=!!(e&&e.depth&&e.depth>1),this.pmremVersion=0,this.normalized=!1}get width(){return this.source.getSize(O0).x}get height(){return this.source.getSize(O0).y}get depth(){return this.source.getSize(O0).z}get image(){return this.source.data}set image(e){this.source.data=e}updateMatrix(){this.matrix.setUvTransform(this.offset.x,this.offset.y,this.repeat.x,this.repeat.y,this.rotation,this.center.x,this.center.y)}addUpdateRange(e,t){this.updateRanges.push({start:e,count:t})}clearUpdateRanges(){this.updateRanges.length=0}clone(){return new this.constructor().copy(this)}copy(e){return this.name=e.name,this.source=e.source,this.mipmaps=e.mipmaps.slice(0),this.mapping=e.mapping,this.channel=e.channel,this.wrapS=e.wrapS,this.wrapT=e.wrapT,this.magFilter=e.magFilter,this.minFilter=e.minFilter,this.anisotropy=e.anisotropy,this.format=e.format,this.internalFormat=e.internalFormat,this.type=e.type,this.normalized=e.normalized,this.offset.copy(e.offset),this.repeat.copy(e.repeat),this.center.copy(e.center),this.rotation=e.rotation,this.matrixAutoUpdate=e.matrixAutoUpdate,this.matrix.copy(e.matrix),this.generateMipmaps=e.generateMipmaps,this.premultiplyAlpha=e.premultiplyAlpha,this.flipY=e.flipY,this.unpackAlignment=e.unpackAlignment,this.colorSpace=e.colorSpace,this.renderTarget=e.renderTarget,this.isRenderTargetTexture=e.isRenderTargetTexture,this.isArrayTexture=e.isArrayTexture,this.userData=JSON.parse(JSON.stringify(e.userData)),this.needsUpdate=!0,this}setValues(e){for(let t in e){let n=e[t];if(n===void 0){we(`Texture.setValues(): parameter '${t}' has value of undefined.`);continue}let s=this[t];if(s===void 0){we(`Texture.setValues(): property '${t}' does not exist.`);continue}s&&n&&s.isVector2&&n.isVector2||s&&n&&s.isVector3&&n.isVector3||s&&n&&s.isMatrix3&&n.isMatrix3?s.copy(n):this[t]=n}}toJSON(e){let t=e===void 0||typeof e=="string";if(!t&&e.textures[this.uuid]!==void 0)return e.textures[this.uuid];let n={metadata:{version:4.7,type:"Texture",generator:"Texture.toJSON"},uuid:this.uuid,name:this.name,image:this.source.toJSON(e).uuid,mapping:this.mapping,channel:this.channel,repeat:[this.repeat.x,this.repeat.y],offset:[this.offset.x,this.offset.y],center:[this.center.x,this.center.y],rotation:this.rotation,wrap:[this.wrapS,this.wrapT],format:this.format,internalFormat:this.internalFormat,type:this.type,normalized:this.normalized,colorSpace:this.colorSpace,minFilter:this.minFilter,magFilter:this.magFilter,anisotropy:this.anisotropy,flipY:this.flipY,generateMipmaps:this.generateMipmaps,premultiplyAlpha:this.premultiplyAlpha,unpackAlignment:this.unpackAlignment};return Object.keys(this.userData).length>0&&(n.userData=this.userData),t||(e.textures[this.uuid]=n),n}dispose(){this.dispatchEvent({type:"dispose"})}transformUv(e){if(this.mapping!==Ma)return e;if(e.applyMatrix3(this.matrix),e.x<0||e.x>1)switch(this.wrapS){case or:e.x=e.x-Math.floor(e.x);break;case cn:e.x=e.x<0?0:1;break;case lr:Math.abs(Math.floor(e.x)%2)===1?e.x=Math.ceil(e.x)-e.x:e.x=e.x-Math.floor(e.x);break}if(e.y<0||e.y>1)switch(this.wrapT){case or:e.y=e.y-Math.floor(e.y);break;case cn:e.y=e.y<0?0:1;break;case lr:Math.abs(Math.floor(e.y)%2)===1?e.y=Math.ceil(e.y)-e.y:e.y=e.y-Math.floor(e.y);break}return this.flipY&&(e.y=1-e.y),e}set needsUpdate(e){e===!0&&(this.version++,this.source.needsUpdate=!0)}set needsPMREMUpdate(e){e===!0&&this.pmremVersion++}};Ut.DEFAULT_IMAGE=null;Ut.DEFAULT_MAPPING=Ma;Ut.DEFAULT_ANISOTROPY=1;var za=class za{constructor(e=0,t=0,n=0,s=1){this.x=e,this.y=t,this.z=n,this.w=s}get width(){return this.z}set width(e){this.z=e}get height(){return this.w}set height(e){this.w=e}set(e,t,n,s){return this.x=e,this.y=t,this.z=n,this.w=s,this}setScalar(e){return this.x=e,this.y=e,this.z=e,this.w=e,this}setX(e){return this.x=e,this}setY(e){return this.y=e,this}setZ(e){return this.z=e,this}setW(e){return this.w=e,this}setComponent(e,t){switch(e){case 0:this.x=t;break;case 1:this.y=t;break;case 2:this.z=t;break;case 3:this.w=t;break;default:throw new Error("THREE.Vector4: index is out of range: "+e)}return this}getComponent(e){switch(e){case 0:return this.x;case 1:return this.y;case 2:return this.z;case 3:return this.w;default:throw new Error("THREE.Vector4: index is out of range: "+e)}}clone(){return new this.constructor(this.x,this.y,this.z,this.w)}copy(e){return this.x=e.x,this.y=e.y,this.z=e.z,this.w=e.w!==void 0?e.w:1,this}add(e){return this.x+=e.x,this.y+=e.y,this.z+=e.z,this.w+=e.w,this}addScalar(e){return this.x+=e,this.y+=e,this.z+=e,this.w+=e,this}addVectors(e,t){return this.x=e.x+t.x,this.y=e.y+t.y,this.z=e.z+t.z,this.w=e.w+t.w,this}addScaledVector(e,t){return this.x+=e.x*t,this.y+=e.y*t,this.z+=e.z*t,this.w+=e.w*t,this}sub(e){return this.x-=e.x,this.y-=e.y,this.z-=e.z,this.w-=e.w,this}subScalar(e){return this.x-=e,this.y-=e,this.z-=e,this.w-=e,this}subVectors(e,t){return this.x=e.x-t.x,this.y=e.y-t.y,this.z=e.z-t.z,this.w=e.w-t.w,this}multiply(e){return this.x*=e.x,this.y*=e.y,this.z*=e.z,this.w*=e.w,this}multiplyScalar(e){return this.x*=e,this.y*=e,this.z*=e,this.w*=e,this}applyMatrix4(e){let t=this.x,n=this.y,s=this.z,r=this.w,a=e.elements;return this.x=a[0]*t+a[4]*n+a[8]*s+a[12]*r,this.y=a[1]*t+a[5]*n+a[9]*s+a[13]*r,this.z=a[2]*t+a[6]*n+a[10]*s+a[14]*r,this.w=a[3]*t+a[7]*n+a[11]*s+a[15]*r,this}divide(e){return this.x/=e.x,this.y/=e.y,this.z/=e.z,this.w/=e.w,this}divideScalar(e){return this.multiplyScalar(1/e)}setAxisAngleFromQuaternion(e){this.w=2*Math.acos(e.w);let t=Math.sqrt(1-e.w*e.w);return t<1e-4?(this.x=1,this.y=0,this.z=0):(this.x=e.x/t,this.y=e.y/t,this.z=e.z/t),this}setAxisAngleFromRotationMatrix(e){let t,n,s,r,c=e.elements,l=c[0],u=c[4],f=c[8],h=c[1],g=c[5],_=c[9],M=c[2],m=c[6],d=c[10];if(Math.abs(u-h)<.01&&Math.abs(f-M)<.01&&Math.abs(_-m)<.01){if(Math.abs(u+h)<.1&&Math.abs(f+M)<.1&&Math.abs(_+m)<.1&&Math.abs(l+g+d-3)<.1)return this.set(1,0,0,0),this;t=Math.PI;let C=(l+1)/2,y=(g+1)/2,E=(d+1)/2,b=(u+h)/4,w=(f+M)/4,x=(_+m)/4;return C>y&&C>E?C<.01?(n=0,s=.707106781,r=.707106781):(n=Math.sqrt(C),s=b/n,r=w/n):y>E?y<.01?(n=.707106781,s=0,r=.707106781):(s=Math.sqrt(y),n=b/s,r=x/s):E<.01?(n=.707106781,s=.707106781,r=0):(r=Math.sqrt(E),n=w/r,s=x/r),this.set(n,s,r,t),this}let A=Math.sqrt((m-_)*(m-_)+(f-M)*(f-M)+(h-u)*(h-u));return Math.abs(A)<.001&&(A=1),this.x=(m-_)/A,this.y=(f-M)/A,this.z=(h-u)/A,this.w=Math.acos((l+g+d-1)/2),this}setFromMatrixPosition(e){let t=e.elements;return this.x=t[12],this.y=t[13],this.z=t[14],this.w=t[15],this}min(e){return this.x=Math.min(this.x,e.x),this.y=Math.min(this.y,e.y),this.z=Math.min(this.z,e.z),this.w=Math.min(this.w,e.w),this}max(e){return this.x=Math.max(this.x,e.x),this.y=Math.max(this.y,e.y),this.z=Math.max(this.z,e.z),this.w=Math.max(this.w,e.w),this}clamp(e,t){return this.x=Ve(this.x,e.x,t.x),this.y=Ve(this.y,e.y,t.y),this.z=Ve(this.z,e.z,t.z),this.w=Ve(this.w,e.w,t.w),this}clampScalar(e,t){return this.x=Ve(this.x,e,t),this.y=Ve(this.y,e,t),this.z=Ve(this.z,e,t),this.w=Ve(this.w,e,t),this}clampLength(e,t){let n=this.length();return this.divideScalar(n||1).multiplyScalar(Ve(n,e,t))}floor(){return this.x=Math.floor(this.x),this.y=Math.floor(this.y),this.z=Math.floor(this.z),this.w=Math.floor(this.w),this}ceil(){return this.x=Math.ceil(this.x),this.y=Math.ceil(this.y),this.z=Math.ceil(this.z),this.w=Math.ceil(this.w),this}round(){return this.x=Math.round(this.x),this.y=Math.round(this.y),this.z=Math.round(this.z),this.w=Math.round(this.w),this}roundToZero(){return this.x=Math.trunc(this.x),this.y=Math.trunc(this.y),this.z=Math.trunc(this.z),this.w=Math.trunc(this.w),this}negate(){return this.x=-this.x,this.y=-this.y,this.z=-this.z,this.w=-this.w,this}dot(e){return this.x*e.x+this.y*e.y+this.z*e.z+this.w*e.w}lengthSq(){return this.x*this.x+this.y*this.y+this.z*this.z+this.w*this.w}length(){return Math.sqrt(this.x*this.x+this.y*this.y+this.z*this.z+this.w*this.w)}manhattanLength(){return Math.abs(this.x)+Math.abs(this.y)+Math.abs(this.z)+Math.abs(this.w)}normalize(){return this.divideScalar(this.length()||1)}setLength(e){return this.normalize().multiplyScalar(e)}lerp(e,t){return this.x+=(e.x-this.x)*t,this.y+=(e.y-this.y)*t,this.z+=(e.z-this.z)*t,this.w+=(e.w-this.w)*t,this}lerpVectors(e,t,n){return this.x=e.x+(t.x-e.x)*n,this.y=e.y+(t.y-e.y)*n,this.z=e.z+(t.z-e.z)*n,this.w=e.w+(t.w-e.w)*n,this}equals(e){return e.x===this.x&&e.y===this.y&&e.z===this.z&&e.w===this.w}fromArray(e,t=0){return this.x=e[t],this.y=e[t+1],this.z=e[t+2],this.w=e[t+3],this}toArray(e=[],t=0){return e[t]=this.x,e[t+1]=this.y,e[t+2]=this.z,e[t+3]=this.w,e}fromBufferAttribute(e,t){return this.x=e.getX(t),this.y=e.getY(t),this.z=e.getZ(t),this.w=e.getW(t),this}random(){return this.x=Math.random(),this.y=Math.random(),this.z=Math.random(),this.w=Math.random(),this}*[Symbol.iterator](){yield this.x,yield this.y,yield this.z,yield this.w}};za.prototype.isVector4=!0;var tt=za,dr=class extends dn{constructor(e=1,t=1,n={}){super(),n=Object.assign({generateMipmaps:!1,internalFormat:null,minFilter:bt,depthBuffer:!0,stencilBuffer:!1,resolveDepthBuffer:!0,resolveStencilBuffer:!0,depthTexture:null,samples:0,count:1,depth:1,multiview:!1,useArrayDepthTexture:!1},n),this.isRenderTarget=!0,this.width=e,this.height=t,this.depth=n.depth,this.scissor=new tt(0,0,e,t),this.scissorTest=!1,this.viewport=new tt(0,0,e,t),this.textures=[];let s={width:e,height:t,depth:n.depth},r=new Ut(s),a=n.count;for(let o=0;o<a;o++)this.textures[o]=r.clone(),this.textures[o].isRenderTargetTexture=!0,this.textures[o].renderTarget=this;this._setTextureOptions(n),this.depthBuffer=n.depthBuffer,this.stencilBuffer=n.stencilBuffer,this.resolveDepthBuffer=n.resolveDepthBuffer,this.resolveStencilBuffer=n.resolveStencilBuffer,this._depthTexture=null,this.depthTexture=n.depthTexture,this.samples=n.samples,this.multiview=n.multiview,this.useArrayDepthTexture=n.useArrayDepthTexture}_setTextureOptions(e={}){let t={minFilter:bt,generateMipmaps:!1,flipY:!1,internalFormat:null};e.mapping!==void 0&&(t.mapping=e.mapping),e.wrapS!==void 0&&(t.wrapS=e.wrapS),e.wrapT!==void 0&&(t.wrapT=e.wrapT),e.wrapR!==void 0&&(t.wrapR=e.wrapR),e.magFilter!==void 0&&(t.magFilter=e.magFilter),e.minFilter!==void 0&&(t.minFilter=e.minFilter),e.format!==void 0&&(t.format=e.format),e.type!==void 0&&(t.type=e.type),e.anisotropy!==void 0&&(t.anisotropy=e.anisotropy),e.colorSpace!==void 0&&(t.colorSpace=e.colorSpace),e.flipY!==void 0&&(t.flipY=e.flipY),e.generateMipmaps!==void 0&&(t.generateMipmaps=e.generateMipmaps),e.internalFormat!==void 0&&(t.internalFormat=e.internalFormat);for(let n=0;n<this.textures.length;n++)this.textures[n].setValues(t)}get texture(){return this.textures[0]}set texture(e){this.textures[0]=e}set depthTexture(e){this._depthTexture!==null&&(this._depthTexture.renderTarget=null),e!==null&&(e.renderTarget=this),this._depthTexture=e}get depthTexture(){return this._depthTexture}setSize(e,t,n=1){if(this.width!==e||this.height!==t||this.depth!==n){this.width=e,this.height=t,this.depth=n;for(let s=0,r=this.textures.length;s<r;s++)this.textures[s].image.width=e,this.textures[s].image.height=t,this.textures[s].image.depth=n,this.textures[s].isData3DTexture!==!0&&(this.textures[s].isArrayTexture=this.textures[s].image.depth>1);this.dispose()}this.viewport.set(0,0,e,t),this.scissor.set(0,0,e,t)}clone(){return new this.constructor().copy(this)}copy(e){this.width=e.width,this.height=e.height,this.depth=e.depth,this.scissor.copy(e.scissor),this.scissorTest=e.scissorTest,this.viewport.copy(e.viewport),this.textures.length=0;for(let t=0,n=e.textures.length;t<n;t++){this.textures[t]=e.textures[t].clone(),this.textures[t].isRenderTargetTexture=!0,this.textures[t].renderTarget=this;let s=Object.assign({},e.textures[t].image);this.textures[t].source=new Ai(s)}return this.depthBuffer=e.depthBuffer,this.stencilBuffer=e.stencilBuffer,this.resolveDepthBuffer=e.resolveDepthBuffer,this.resolveStencilBuffer=e.resolveStencilBuffer,e.depthTexture!==null&&(this.depthTexture=e.depthTexture.clone()),this.samples=e.samples,this.multiview=e.multiview,this.useArrayDepthTexture=e.useArrayDepthTexture,this}dispose(){this.dispatchEvent({type:"dispose"})}},gt=class extends dr{constructor(e=1,t=1,n={}){super(e,t,n),this.isWebGLRenderTarget=!0}},Ji=class extends Ut{constructor(e=null,t=1,n=1,s=1){super(null),this.isDataArrayTexture=!0,this.image={data:e,width:t,height:n,depth:s},this.magFilter=Mt,this.minFilter=Mt,this.wrapR=cn,this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1,this.layerUpdates=new Set}addLayerUpdate(e){this.layerUpdates.add(e)}clearLayerUpdates(){this.layerUpdates.clear()}};var fr=class extends Ut{constructor(e=null,t=1,n=1,s=1){super(null),this.isData3DTexture=!0,this.image={data:e,width:t,height:n,depth:s},this.magFilter=Mt,this.minFilter=Mt,this.wrapR=cn,this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1}};var Ir=class Ir{constructor(e,t,n,s,r,a,o,c,l,u,f,h,g,_,M,m){this.elements=[1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1],e!==void 0&&this.set(e,t,n,s,r,a,o,c,l,u,f,h,g,_,M,m)}set(e,t,n,s,r,a,o,c,l,u,f,h,g,_,M,m){let d=this.elements;return d[0]=e,d[4]=t,d[8]=n,d[12]=s,d[1]=r,d[5]=a,d[9]=o,d[13]=c,d[2]=l,d[6]=u,d[10]=f,d[14]=h,d[3]=g,d[7]=_,d[11]=M,d[15]=m,this}identity(){return this.set(1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1),this}clone(){return new Ir().fromArray(this.elements)}copy(e){let t=this.elements,n=e.elements;return t[0]=n[0],t[1]=n[1],t[2]=n[2],t[3]=n[3],t[4]=n[4],t[5]=n[5],t[6]=n[6],t[7]=n[7],t[8]=n[8],t[9]=n[9],t[10]=n[10],t[11]=n[11],t[12]=n[12],t[13]=n[13],t[14]=n[14],t[15]=n[15],this}copyPosition(e){let t=this.elements,n=e.elements;return t[12]=n[12],t[13]=n[13],t[14]=n[14],this}setFromMatrix3(e){let t=e.elements;return this.set(t[0],t[3],t[6],0,t[1],t[4],t[7],0,t[2],t[5],t[8],0,0,0,0,1),this}extractBasis(e,t,n){return this.determinantAffine()===0?(e.set(1,0,0),t.set(0,1,0),n.set(0,0,1),this):(e.setFromMatrixColumn(this,0),t.setFromMatrixColumn(this,1),n.setFromMatrixColumn(this,2),this)}makeBasis(e,t,n){return this.set(e.x,t.x,n.x,0,e.y,t.y,n.y,0,e.z,t.z,n.z,0,0,0,0,1),this}extractRotation(e){if(e.determinantAffine()===0)return this.identity();let t=this.elements,n=e.elements,s=1/fi.setFromMatrixColumn(e,0).length(),r=1/fi.setFromMatrixColumn(e,1).length(),a=1/fi.setFromMatrixColumn(e,2).length();return t[0]=n[0]*s,t[1]=n[1]*s,t[2]=n[2]*s,t[3]=0,t[4]=n[4]*r,t[5]=n[5]*r,t[6]=n[6]*r,t[7]=0,t[8]=n[8]*a,t[9]=n[9]*a,t[10]=n[10]*a,t[11]=0,t[12]=0,t[13]=0,t[14]=0,t[15]=1,this}makeRotationFromEuler(e){let t=this.elements,n=e.x,s=e.y,r=e.z,a=Math.cos(n),o=Math.sin(n),c=Math.cos(s),l=Math.sin(s),u=Math.cos(r),f=Math.sin(r);if(e.order==="XYZ"){let h=a*u,g=a*f,_=o*u,M=o*f;t[0]=c*u,t[4]=-c*f,t[8]=l,t[1]=g+_*l,t[5]=h-M*l,t[9]=-o*c,t[2]=M-h*l,t[6]=_+g*l,t[10]=a*c}else if(e.order==="YXZ"){let h=c*u,g=c*f,_=l*u,M=l*f;t[0]=h+M*o,t[4]=_*o-g,t[8]=a*l,t[1]=a*f,t[5]=a*u,t[9]=-o,t[2]=g*o-_,t[6]=M+h*o,t[10]=a*c}else if(e.order==="ZXY"){let h=c*u,g=c*f,_=l*u,M=l*f;t[0]=h-M*o,t[4]=-a*f,t[8]=_+g*o,t[1]=g+_*o,t[5]=a*u,t[9]=M-h*o,t[2]=-a*l,t[6]=o,t[10]=a*c}else if(e.order==="ZYX"){let h=a*u,g=a*f,_=o*u,M=o*f;t[0]=c*u,t[4]=_*l-g,t[8]=h*l+M,t[1]=c*f,t[5]=M*l+h,t[9]=g*l-_,t[2]=-l,t[6]=o*c,t[10]=a*c}else if(e.order==="YZX"){let h=a*c,g=a*l,_=o*c,M=o*l;t[0]=c*u,t[4]=M-h*f,t[8]=_*f+g,t[1]=f,t[5]=a*u,t[9]=-o*u,t[2]=-l*u,t[6]=g*f+_,t[10]=h-M*f}else if(e.order==="XZY"){let h=a*c,g=a*l,_=o*c,M=o*l;t[0]=c*u,t[4]=-f,t[8]=l*u,t[1]=h*f+M,t[5]=a*u,t[9]=g*f-_,t[2]=_*f-g,t[6]=o*u,t[10]=M*f+h}return t[3]=0,t[7]=0,t[11]=0,t[12]=0,t[13]=0,t[14]=0,t[15]=1,this}makeRotationFromQuaternion(e){return this.compose(oc,e,lc)}lookAt(e,t,n){let s=this.elements;return zt.subVectors(e,t),zt.lengthSq()===0&&(zt.z=1),zt.normalize(),Pn.crossVectors(n,zt),Pn.lengthSq()===0&&(Math.abs(n.z)===1?zt.x+=1e-4:zt.z+=1e-4,zt.normalize(),Pn.crossVectors(n,zt)),Pn.normalize(),Rs.crossVectors(zt,Pn),s[0]=Pn.x,s[4]=Rs.x,s[8]=zt.x,s[1]=Pn.y,s[5]=Rs.y,s[9]=zt.y,s[2]=Pn.z,s[6]=Rs.z,s[10]=zt.z,this}multiply(e){return this.multiplyMatrices(this,e)}premultiply(e){return this.multiplyMatrices(e,this)}multiplyMatrices(e,t){let n=e.elements,s=t.elements,r=this.elements,a=n[0],o=n[4],c=n[8],l=n[12],u=n[1],f=n[5],h=n[9],g=n[13],_=n[2],M=n[6],m=n[10],d=n[14],A=n[3],C=n[7],y=n[11],E=n[15],b=s[0],w=s[4],x=s[8],T=s[12],I=s[1],R=s[5],F=s[9],Y=s[13],Z=s[2],z=s[6],X=s[10],H=s[14],O=s[3],Q=s[7],te=s[11],de=s[15];return r[0]=a*b+o*I+c*Z+l*O,r[4]=a*w+o*R+c*z+l*Q,r[8]=a*x+o*F+c*X+l*te,r[12]=a*T+o*Y+c*H+l*de,r[1]=u*b+f*I+h*Z+g*O,r[5]=u*w+f*R+h*z+g*Q,r[9]=u*x+f*F+h*X+g*te,r[13]=u*T+f*Y+h*H+g*de,r[2]=_*b+M*I+m*Z+d*O,r[6]=_*w+M*R+m*z+d*Q,r[10]=_*x+M*F+m*X+d*te,r[14]=_*T+M*Y+m*H+d*de,r[3]=A*b+C*I+y*Z+E*O,r[7]=A*w+C*R+y*z+E*Q,r[11]=A*x+C*F+y*X+E*te,r[15]=A*T+C*Y+y*H+E*de,this}multiplyScalar(e){let t=this.elements;return t[0]*=e,t[4]*=e,t[8]*=e,t[12]*=e,t[1]*=e,t[5]*=e,t[9]*=e,t[13]*=e,t[2]*=e,t[6]*=e,t[10]*=e,t[14]*=e,t[3]*=e,t[7]*=e,t[11]*=e,t[15]*=e,this}determinant(){let e=this.elements,t=e[0],n=e[4],s=e[8],r=e[12],a=e[1],o=e[5],c=e[9],l=e[13],u=e[2],f=e[6],h=e[10],g=e[14],_=e[3],M=e[7],m=e[11],d=e[15],A=c*g-l*h,C=o*g-l*f,y=o*h-c*f,E=a*g-l*u,b=a*h-c*u,w=a*f-o*u;return t*(M*A-m*C+d*y)-n*(_*A-m*E+d*b)+s*(_*C-M*E+d*w)-r*(_*y-M*b+m*w)}determinantAffine(){let e=this.elements,t=e[0],n=e[4],s=e[8],r=e[1],a=e[5],o=e[9],c=e[2],l=e[6],u=e[10];return t*(a*u-o*l)-n*(r*u-o*c)+s*(r*l-a*c)}transpose(){let e=this.elements,t;return t=e[1],e[1]=e[4],e[4]=t,t=e[2],e[2]=e[8],e[8]=t,t=e[6],e[6]=e[9],e[9]=t,t=e[3],e[3]=e[12],e[12]=t,t=e[7],e[7]=e[13],e[13]=t,t=e[11],e[11]=e[14],e[14]=t,this}setPosition(e,t,n){let s=this.elements;return e.isVector3?(s[12]=e.x,s[13]=e.y,s[14]=e.z):(s[12]=e,s[13]=t,s[14]=n),this}invert(){let e=this.elements,t=e[0],n=e[1],s=e[2],r=e[3],a=e[4],o=e[5],c=e[6],l=e[7],u=e[8],f=e[9],h=e[10],g=e[11],_=e[12],M=e[13],m=e[14],d=e[15],A=t*o-n*a,C=t*c-s*a,y=t*l-r*a,E=n*c-s*o,b=n*l-r*o,w=s*l-r*c,x=u*M-f*_,T=u*m-h*_,I=u*d-g*_,R=f*m-h*M,F=f*d-g*M,Y=h*d-g*m,Z=A*Y-C*F+y*R+E*I-b*T+w*x;if(Z===0)return this.set(0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0);let z=1/Z;return e[0]=(o*Y-c*F+l*R)*z,e[1]=(s*F-n*Y-r*R)*z,e[2]=(M*w-m*b+d*E)*z,e[3]=(h*b-f*w-g*E)*z,e[4]=(c*I-a*Y-l*T)*z,e[5]=(t*Y-s*I+r*T)*z,e[6]=(m*y-_*w-d*C)*z,e[7]=(u*w-h*y+g*C)*z,e[8]=(a*F-o*I+l*x)*z,e[9]=(n*I-t*F-r*x)*z,e[10]=(_*b-M*y+d*A)*z,e[11]=(f*y-u*b-g*A)*z,e[12]=(o*T-a*R-c*x)*z,e[13]=(t*R-n*T+s*x)*z,e[14]=(M*C-_*E-m*A)*z,e[15]=(u*E-f*C+h*A)*z,this}scale(e){let t=this.elements,n=e.x,s=e.y,r=e.z;return t[0]*=n,t[4]*=s,t[8]*=r,t[1]*=n,t[5]*=s,t[9]*=r,t[2]*=n,t[6]*=s,t[10]*=r,t[3]*=n,t[7]*=s,t[11]*=r,this}getMaxScaleOnAxis(){let e=this.elements,t=e[0]*e[0]+e[1]*e[1]+e[2]*e[2],n=e[4]*e[4]+e[5]*e[5]+e[6]*e[6],s=e[8]*e[8]+e[9]*e[9]+e[10]*e[10];return Math.sqrt(Math.max(t,n,s))}makeTranslation(e,t,n){return e.isVector3?this.set(1,0,0,e.x,0,1,0,e.y,0,0,1,e.z,0,0,0,1):this.set(1,0,0,e,0,1,0,t,0,0,1,n,0,0,0,1),this}makeRotationX(e){let t=Math.cos(e),n=Math.sin(e);return this.set(1,0,0,0,0,t,-n,0,0,n,t,0,0,0,0,1),this}makeRotationY(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,0,n,0,0,1,0,0,-n,0,t,0,0,0,0,1),this}makeRotationZ(e){let t=Math.cos(e),n=Math.sin(e);return this.set(t,-n,0,0,n,t,0,0,0,0,1,0,0,0,0,1),this}makeRotationAxis(e,t){let n=Math.cos(t),s=Math.sin(t),r=1-n,a=e.x,o=e.y,c=e.z,l=r*a,u=r*o;return this.set(l*a+n,l*o-s*c,l*c+s*o,0,l*o+s*c,u*o+n,u*c-s*a,0,l*c-s*o,u*c+s*a,r*c*c+n,0,0,0,0,1),this}makeScale(e,t,n){return this.set(e,0,0,0,0,t,0,0,0,0,n,0,0,0,0,1),this}makeShear(e,t,n,s,r,a){return this.set(1,n,r,0,e,1,a,0,t,s,1,0,0,0,0,1),this}compose(e,t,n){let s=this.elements,r=t._x,a=t._y,o=t._z,c=t._w,l=r+r,u=a+a,f=o+o,h=r*l,g=r*u,_=r*f,M=a*u,m=a*f,d=o*f,A=c*l,C=c*u,y=c*f,E=n.x,b=n.y,w=n.z;return s[0]=(1-(M+d))*E,s[1]=(g+y)*E,s[2]=(_-C)*E,s[3]=0,s[4]=(g-y)*b,s[5]=(1-(h+d))*b,s[6]=(m+A)*b,s[7]=0,s[8]=(_+C)*w,s[9]=(m-A)*w,s[10]=(1-(h+M))*w,s[11]=0,s[12]=e.x,s[13]=e.y,s[14]=e.z,s[15]=1,this}decompose(e,t,n){let s=this.elements;e.x=s[12],e.y=s[13],e.z=s[14];let r=this.determinantAffine();if(r===0)return n.set(1,1,1),t.identity(),this;let a=fi.set(s[0],s[1],s[2]).length(),o=fi.set(s[4],s[5],s[6]).length(),c=fi.set(s[8],s[9],s[10]).length();r<0&&(a=-a),Jt.copy(this);let l=1/a,u=1/o,f=1/c;return Jt.elements[0]*=l,Jt.elements[1]*=l,Jt.elements[2]*=l,Jt.elements[4]*=u,Jt.elements[5]*=u,Jt.elements[6]*=u,Jt.elements[8]*=f,Jt.elements[9]*=f,Jt.elements[10]*=f,t.setFromRotationMatrix(Jt),n.x=a,n.y=o,n.z=c,this}makePerspective(e,t,n,s,r,a,o=Qt,c=!1){let l=this.elements,u=2*r/(t-e),f=2*r/(n-s),h=(t+e)/(t-e),g=(n+s)/(n-s),_,M;if(c)_=r/(a-r),M=a*r/(a-r);else if(o===Qt)_=-(a+r)/(a-r),M=-2*a*r/(a-r);else if(o===Yi)_=-a/(a-r),M=-a*r/(a-r);else throw new Error("THREE.Matrix4.makePerspective(): Invalid coordinate system: "+o);return l[0]=u,l[4]=0,l[8]=h,l[12]=0,l[1]=0,l[5]=f,l[9]=g,l[13]=0,l[2]=0,l[6]=0,l[10]=_,l[14]=M,l[3]=0,l[7]=0,l[11]=-1,l[15]=0,this}makeOrthographic(e,t,n,s,r,a,o=Qt,c=!1){let l=this.elements,u=2/(t-e),f=2/(n-s),h=-(t+e)/(t-e),g=-(n+s)/(n-s),_,M;if(c)_=1/(a-r),M=a/(a-r);else if(o===Qt)_=-2/(a-r),M=-(a+r)/(a-r);else if(o===Yi)_=-1/(a-r),M=-r/(a-r);else throw new Error("THREE.Matrix4.makeOrthographic(): Invalid coordinate system: "+o);return l[0]=u,l[4]=0,l[8]=0,l[12]=h,l[1]=0,l[5]=f,l[9]=0,l[13]=g,l[2]=0,l[6]=0,l[10]=_,l[14]=M,l[3]=0,l[7]=0,l[11]=0,l[15]=1,this}equals(e){let t=this.elements,n=e.elements;for(let s=0;s<16;s++)if(t[s]!==n[s])return!1;return!0}fromArray(e,t=0){for(let n=0;n<16;n++)this.elements[n]=e[n+t];return this}toArray(e=[],t=0){let n=this.elements;return e[t]=n[0],e[t+1]=n[1],e[t+2]=n[2],e[t+3]=n[3],e[t+4]=n[4],e[t+5]=n[5],e[t+6]=n[6],e[t+7]=n[7],e[t+8]=n[8],e[t+9]=n[9],e[t+10]=n[10],e[t+11]=n[11],e[t+12]=n[12],e[t+13]=n[13],e[t+14]=n[14],e[t+15]=n[15],e}};Ir.prototype.isMatrix4=!0;var at=Ir,fi=new N,Jt=new at,oc=new N(0,0,0),lc=new N(1,1,1),Pn=new N,Rs=new N,zt=new N,xo=new at,vo=new fn,Bn=class i{constructor(e=0,t=0,n=0,s=i.DEFAULT_ORDER){this.isEuler=!0,this._x=e,this._y=t,this._z=n,this._order=s}get x(){return this._x}set x(e){this._x=e,this._onChangeCallback()}get y(){return this._y}set y(e){this._y=e,this._onChangeCallback()}get z(){return this._z}set z(e){this._z=e,this._onChangeCallback()}get order(){return this._order}set order(e){this._order=e,this._onChangeCallback()}set(e,t,n,s=this._order){return this._x=e,this._y=t,this._z=n,this._order=s,this._onChangeCallback(),this}clone(){return new this.constructor(this._x,this._y,this._z,this._order)}copy(e){return this._x=e._x,this._y=e._y,this._z=e._z,this._order=e._order,this._onChangeCallback(),this}setFromRotationMatrix(e,t=this._order,n=!0){let s=e.elements,r=s[0],a=s[4],o=s[8],c=s[1],l=s[5],u=s[9],f=s[2],h=s[6],g=s[10];switch(t){case"XYZ":this._y=Math.asin(Ve(o,-1,1)),Math.abs(o)<.9999999?(this._x=Math.atan2(-u,g),this._z=Math.atan2(-a,r)):(this._x=Math.atan2(h,l),this._z=0);break;case"YXZ":this._x=Math.asin(-Ve(u,-1,1)),Math.abs(u)<.9999999?(this._y=Math.atan2(o,g),this._z=Math.atan2(c,l)):(this._y=Math.atan2(-f,r),this._z=0);break;case"ZXY":this._x=Math.asin(Ve(h,-1,1)),Math.abs(h)<.9999999?(this._y=Math.atan2(-f,g),this._z=Math.atan2(-a,l)):(this._y=0,this._z=Math.atan2(c,r));break;case"ZYX":this._y=Math.asin(-Ve(f,-1,1)),Math.abs(f)<.9999999?(this._x=Math.atan2(h,g),this._z=Math.atan2(c,r)):(this._x=0,this._z=Math.atan2(-a,l));break;case"YZX":this._z=Math.asin(Ve(c,-1,1)),Math.abs(c)<.9999999?(this._x=Math.atan2(-u,l),this._y=Math.atan2(-f,r)):(this._x=0,this._y=Math.atan2(o,g));break;case"XZY":this._z=Math.asin(-Ve(a,-1,1)),Math.abs(a)<.9999999?(this._x=Math.atan2(h,l),this._y=Math.atan2(o,r)):(this._x=Math.atan2(-u,g),this._y=0);break;default:we("Euler: .setFromRotationMatrix() encountered an unknown order: "+t)}return this._order=t,n===!0&&this._onChangeCallback(),this}setFromQuaternion(e,t,n){return xo.makeRotationFromQuaternion(e),this.setFromRotationMatrix(xo,t,n)}setFromVector3(e,t=this._order){return this.set(e.x,e.y,e.z,t)}reorder(e){return vo.setFromEuler(this),this.setFromQuaternion(vo,e)}equals(e){return e._x===this._x&&e._y===this._y&&e._z===this._z&&e._order===this._order}fromArray(e){return this._x=e[0],this._y=e[1],this._z=e[2],e[3]!==void 0&&(this._order=e[3]),this._onChangeCallback(),this}toArray(e=[],t=0){return e[t]=this._x,e[t+1]=this._y,e[t+2]=this._z,e[t+3]=this._order,e}_onChange(e){return this._onChangeCallback=e,this}_onChangeCallback(){}*[Symbol.iterator](){yield this._x,yield this._y,yield this._z,yield this._order}};Bn.DEFAULT_ORDER="XYZ";var $i=class{constructor(){this.mask=1}set(e){this.mask=(1<<e|0)>>>0}enable(e){this.mask|=1<<e|0}enableAll(){this.mask=-1}toggle(e){this.mask^=1<<e|0}disable(e){this.mask&=~(1<<e|0)}disableAll(){this.mask=0}test(e){return(this.mask&e.mask)!==0}isEnabled(e){return(this.mask&(1<<e|0))!==0}},cc=0,yo=new N,pi=new fn,_n=new at,Ps=new N,Vi=new N,hc=new N,uc=new fn,Mo=new N(1,0,0),So=new N(0,1,0),bo=new N(0,0,1),To={type:"added"},dc={type:"removed"},mi={type:"childadded",child:null},B0={type:"childremoved",child:null},kt=class i extends dn{constructor(){super(),this.isObject3D=!0,Object.defineProperty(this,"id",{value:cc++}),this.uuid=Ss(),this.name="",this.type="Object3D",this.parent=null,this.children=[],this.up=i.DEFAULT_UP.clone();let e=new N,t=new Bn,n=new fn,s=new N(1,1,1);function r(){n.setFromEuler(t,!1)}function a(){t.setFromQuaternion(n,void 0,!1)}t._onChange(r),n._onChange(a),Object.defineProperties(this,{position:{configurable:!0,enumerable:!0,value:e},rotation:{configurable:!0,enumerable:!0,value:t},quaternion:{configurable:!0,enumerable:!0,value:n},scale:{configurable:!0,enumerable:!0,value:s},modelViewMatrix:{value:new at},normalMatrix:{value:new Ie}}),this.matrix=new at,this.matrixWorld=new at,this.matrixAutoUpdate=i.DEFAULT_MATRIX_AUTO_UPDATE,this.matrixWorldAutoUpdate=i.DEFAULT_MATRIX_WORLD_AUTO_UPDATE,this.matrixWorldNeedsUpdate=!1,this.layers=new $i,this.visible=!0,this.castShadow=!1,this.receiveShadow=!1,this.frustumCulled=!0,this.renderOrder=0,this.animations=[],this.customDepthMaterial=void 0,this.customDistanceMaterial=void 0,this.static=!1,this.userData={},this.pivot=null}onBeforeShadow(){}onAfterShadow(){}onBeforeRender(){}onAfterRender(){}applyMatrix4(e){this.matrixAutoUpdate&&this.updateMatrix(),this.matrix.premultiply(e),this.matrix.decompose(this.position,this.quaternion,this.scale)}applyQuaternion(e){return this.quaternion.premultiply(e),this}setRotationFromAxisAngle(e,t){this.quaternion.setFromAxisAngle(e,t)}setRotationFromEuler(e){this.quaternion.setFromEuler(e,!0)}setRotationFromMatrix(e){this.quaternion.setFromRotationMatrix(e)}setRotationFromQuaternion(e){this.quaternion.copy(e)}rotateOnAxis(e,t){return pi.setFromAxisAngle(e,t),this.quaternion.multiply(pi),this}rotateOnWorldAxis(e,t){return pi.setFromAxisAngle(e,t),this.quaternion.premultiply(pi),this}rotateX(e){return this.rotateOnAxis(Mo,e)}rotateY(e){return this.rotateOnAxis(So,e)}rotateZ(e){return this.rotateOnAxis(bo,e)}translateOnAxis(e,t){return yo.copy(e).applyQuaternion(this.quaternion),this.position.add(yo.multiplyScalar(t)),this}translateX(e){return this.translateOnAxis(Mo,e)}translateY(e){return this.translateOnAxis(So,e)}translateZ(e){return this.translateOnAxis(bo,e)}localToWorld(e){return this.updateWorldMatrix(!0,!1),e.applyMatrix4(this.matrixWorld)}worldToLocal(e){return this.updateWorldMatrix(!0,!1),e.applyMatrix4(_n.copy(this.matrixWorld).invert())}lookAt(e,t,n){e.isVector3?Ps.copy(e):Ps.set(e,t,n);let s=this.parent;this.updateWorldMatrix(!0,!1),Vi.setFromMatrixPosition(this.matrixWorld),this.isCamera||this.isLight?_n.lookAt(Vi,Ps,this.up):_n.lookAt(Ps,Vi,this.up),this.quaternion.setFromRotationMatrix(_n),s&&(_n.extractRotation(s.matrixWorld),pi.setFromRotationMatrix(_n),this.quaternion.premultiply(pi.invert()))}add(e){if(arguments.length>1){for(let t=0;t<arguments.length;t++)this.add(arguments[t]);return this}return e===this?(Ce("Object3D.add: object can't be added as a child of itself.",e),this):(e&&e.isObject3D?(e.removeFromParent(),e.parent=this,this.children.push(e),e.dispatchEvent(To),mi.child=e,this.dispatchEvent(mi),mi.child=null):Ce("Object3D.add: object not an instance of THREE.Object3D.",e),this)}remove(e){if(arguments.length>1){for(let n=0;n<arguments.length;n++)this.remove(arguments[n]);return this}let t=this.children.indexOf(e);return t!==-1&&(e.parent=null,this.children.splice(t,1),e.dispatchEvent(dc),B0.child=e,this.dispatchEvent(B0),B0.child=null),this}removeFromParent(){let e=this.parent;return e!==null&&e.remove(this),this}clear(){return this.remove(...this.children)}attach(e){return this.updateWorldMatrix(!0,!1),_n.copy(this.matrixWorld).invert(),e.parent!==null&&(e.parent.updateWorldMatrix(!0,!1),_n.multiply(e.parent.matrixWorld)),e.applyMatrix4(_n),e.removeFromParent(),e.parent=this,this.children.push(e),e.updateWorldMatrix(!1,!0),e.dispatchEvent(To),mi.child=e,this.dispatchEvent(mi),mi.child=null,this}getObjectById(e){return this.getObjectByProperty("id",e)}getObjectByName(e){return this.getObjectByProperty("name",e)}getObjectByProperty(e,t){if(this[e]===t)return this;for(let n=0,s=this.children.length;n<s;n++){let a=this.children[n].getObjectByProperty(e,t);if(a!==void 0)return a}}getObjectsByProperty(e,t,n=[]){this[e]===t&&n.push(this);let s=this.children;for(let r=0,a=s.length;r<a;r++)s[r].getObjectsByProperty(e,t,n);return n}getWorldPosition(e){return this.updateWorldMatrix(!0,!1),e.setFromMatrixPosition(this.matrixWorld)}getWorldQuaternion(e){return this.updateWorldMatrix(!0,!1),this.matrixWorld.decompose(Vi,e,hc),e}getWorldScale(e){return this.updateWorldMatrix(!0,!1),this.matrixWorld.decompose(Vi,uc,e),e}getWorldDirection(e){this.updateWorldMatrix(!0,!1);let t=this.matrixWorld.elements;return e.set(t[8],t[9],t[10]).normalize()}raycast(){}traverse(e){e(this);let t=this.children;for(let n=0,s=t.length;n<s;n++)t[n].traverse(e)}traverseVisible(e){if(this.visible===!1)return;e(this);let t=this.children;for(let n=0,s=t.length;n<s;n++)t[n].traverseVisible(e)}traverseAncestors(e){let t=this.parent;t!==null&&(e(t),t.traverseAncestors(e))}updateMatrix(){this.matrix.compose(this.position,this.quaternion,this.scale);let e=this.pivot;if(e!==null){let t=e.x,n=e.y,s=e.z,r=this.matrix.elements;r[12]+=t-r[0]*t-r[4]*n-r[8]*s,r[13]+=n-r[1]*t-r[5]*n-r[9]*s,r[14]+=s-r[2]*t-r[6]*n-r[10]*s}this.matrixWorldNeedsUpdate=!0}updateMatrixWorld(e){this.matrixAutoUpdate&&this.updateMatrix(),(this.matrixWorldNeedsUpdate||e)&&(this.matrixWorldAutoUpdate===!0&&(this.parent===null?this.matrixWorld.copy(this.matrix):this.matrixWorld.multiplyMatrices(this.parent.matrixWorld,this.matrix)),this.matrixWorldNeedsUpdate=!1,e=!0);let t=this.children;for(let n=0,s=t.length;n<s;n++)t[n].updateMatrixWorld(e)}updateWorldMatrix(e,t,n=!1){let s=this.parent;if(e===!0&&s!==null&&s.updateWorldMatrix(!0,!1),this.matrixAutoUpdate&&this.updateMatrix(),(this.matrixWorldNeedsUpdate||n)&&(this.matrixWorldAutoUpdate===!0&&(this.parent===null?this.matrixWorld.copy(this.matrix):this.matrixWorld.multiplyMatrices(this.parent.matrixWorld,this.matrix)),this.matrixWorldNeedsUpdate=!1,n=!0),t===!0){let r=this.children;for(let a=0,o=r.length;a<o;a++)r[a].updateWorldMatrix(!1,!0,n)}}toJSON(e){let t=e===void 0||typeof e=="string",n={};t&&(e={geometries:{},materials:{},textures:{},images:{},shapes:{},skeletons:{},animations:{},nodes:{}},n.metadata={version:4.7,type:"Object",generator:"Object3D.toJSON"});let s={};s.uuid=this.uuid,s.type=this.type,this.name!==""&&(s.name=this.name),this.castShadow===!0&&(s.castShadow=!0),this.receiveShadow===!0&&(s.receiveShadow=!0),this.visible===!1&&(s.visible=!1),this.frustumCulled===!1&&(s.frustumCulled=!1),this.renderOrder!==0&&(s.renderOrder=this.renderOrder),this.static!==!1&&(s.static=this.static),Object.keys(this.userData).length>0&&(s.userData=this.userData),s.layers=this.layers.mask,s.matrix=this.matrix.toArray(),s.up=this.up.toArray(),this.pivot!==null&&(s.pivot=this.pivot.toArray()),this.matrixAutoUpdate===!1&&(s.matrixAutoUpdate=!1),this.morphTargetDictionary!==void 0&&(s.morphTargetDictionary=Object.assign({},this.morphTargetDictionary)),this.morphTargetInfluences!==void 0&&(s.morphTargetInfluences=this.morphTargetInfluences.slice()),this.isInstancedMesh&&(s.type="InstancedMesh",s.count=this.count,s.instanceMatrix=this.instanceMatrix.toJSON(),this.instanceColor!==null&&(s.instanceColor=this.instanceColor.toJSON())),this.isBatchedMesh&&(s.type="BatchedMesh",s.perObjectFrustumCulled=this.perObjectFrustumCulled,s.sortObjects=this.sortObjects,s.drawRanges=this._drawRanges,s.reservedRanges=this._reservedRanges,s.geometryInfo=this._geometryInfo.map(o=>({...o,boundingBox:o.boundingBox?o.boundingBox.toJSON():void 0,boundingSphere:o.boundingSphere?o.boundingSphere.toJSON():void 0})),s.instanceInfo=this._instanceInfo.map(o=>({...o})),s.availableInstanceIds=this._availableInstanceIds.slice(),s.availableGeometryIds=this._availableGeometryIds.slice(),s.nextIndexStart=this._nextIndexStart,s.nextVertexStart=this._nextVertexStart,s.geometryCount=this._geometryCount,s.maxInstanceCount=this._maxInstanceCount,s.maxVertexCount=this._maxVertexCount,s.maxIndexCount=this._maxIndexCount,s.geometryInitialized=this._geometryInitialized,s.matricesTexture=this._matricesTexture.toJSON(e),s.indirectTexture=this._indirectTexture.toJSON(e),this._colorsTexture!==null&&(s.colorsTexture=this._colorsTexture.toJSON(e)),this.boundingSphere!==null&&(s.boundingSphere=this.boundingSphere.toJSON()),this.boundingBox!==null&&(s.boundingBox=this.boundingBox.toJSON()));function r(o,c){return o[c.uuid]===void 0&&(o[c.uuid]=c.toJSON(e)),c.uuid}if(this.isScene)this.background&&(this.background.isColor?s.background=this.background.toJSON():this.background.isTexture&&(s.background=this.background.toJSON(e).uuid)),this.environment&&this.environment.isTexture&&this.environment.isRenderTargetTexture!==!0&&(s.environment=this.environment.toJSON(e).uuid);else if(this.isMesh||this.isLine||this.isPoints){s.geometry=r(e.geometries,this.geometry);let o=this.geometry.parameters;if(o!==void 0&&o.shapes!==void 0){let c=o.shapes;if(Array.isArray(c))for(let l=0,u=c.length;l<u;l++){let f=c[l];r(e.shapes,f)}else r(e.shapes,c)}}if(this.isSkinnedMesh&&(s.bindMode=this.bindMode,s.bindMatrix=this.bindMatrix.toArray(),this.skeleton!==void 0&&(r(e.skeletons,this.skeleton),s.skeleton=this.skeleton.uuid)),this.material!==void 0)if(Array.isArray(this.material)){let o=[];for(let c=0,l=this.material.length;c<l;c++)o.push(r(e.materials,this.material[c]));s.material=o}else s.material=r(e.materials,this.material);if(this.children.length>0){s.children=[];for(let o=0;o<this.children.length;o++)s.children.push(this.children[o].toJSON(e).object)}if(this.animations.length>0){s.animations=[];for(let o=0;o<this.animations.length;o++){let c=this.animations[o];s.animations.push(r(e.animations,c))}}if(t){let o=a(e.geometries),c=a(e.materials),l=a(e.textures),u=a(e.images),f=a(e.shapes),h=a(e.skeletons),g=a(e.animations),_=a(e.nodes);o.length>0&&(n.geometries=o),c.length>0&&(n.materials=c),l.length>0&&(n.textures=l),u.length>0&&(n.images=u),f.length>0&&(n.shapes=f),h.length>0&&(n.skeletons=h),g.length>0&&(n.animations=g),_.length>0&&(n.nodes=_)}return n.object=s,n;function a(o){let c=[];for(let l in o){let u=o[l];delete u.metadata,c.push(u)}return c}}clone(e){return new this.constructor().copy(this,e)}copy(e,t=!0){if(this.name=e.name,this.up.copy(e.up),this.position.copy(e.position),this.rotation.order=e.rotation.order,this.quaternion.copy(e.quaternion),this.scale.copy(e.scale),this.pivot=e.pivot!==null?e.pivot.clone():null,this.matrix.copy(e.matrix),this.matrixWorld.copy(e.matrixWorld),this.matrixAutoUpdate=e.matrixAutoUpdate,this.matrixWorldAutoUpdate=e.matrixWorldAutoUpdate,this.matrixWorldNeedsUpdate=e.matrixWorldNeedsUpdate,this.layers.mask=e.layers.mask,this.visible=e.visible,this.castShadow=e.castShadow,this.receiveShadow=e.receiveShadow,this.frustumCulled=e.frustumCulled,this.renderOrder=e.renderOrder,this.static=e.static,this.animations=e.animations.slice(),this.userData=JSON.parse(JSON.stringify(e.userData)),t===!0)for(let n=0;n<e.children.length;n++){let s=e.children[n];this.add(s.clone())}return this}};kt.DEFAULT_UP=new N(0,1,0);kt.DEFAULT_MATRIX_AUTO_UPDATE=!0;kt.DEFAULT_MATRIX_WORLD_AUTO_UPDATE=!0;var hn=class extends kt{constructor(){super(),this.isGroup=!0,this.type="Group"}},fc={type:"move"},wi=class{constructor(){this._targetRay=null,this._grip=null,this._hand=null}getHandSpace(){return this._hand===null&&(this._hand=new hn,this._hand.matrixAutoUpdate=!1,this._hand.visible=!1,this._hand.joints={},this._hand.inputState={pinching:!1}),this._hand}getTargetRaySpace(){return this._targetRay===null&&(this._targetRay=new hn,this._targetRay.matrixAutoUpdate=!1,this._targetRay.visible=!1,this._targetRay.hasLinearVelocity=!1,this._targetRay.linearVelocity=new N,this._targetRay.hasAngularVelocity=!1,this._targetRay.angularVelocity=new N),this._targetRay}getGripSpace(){return this._grip===null&&(this._grip=new hn,this._grip.matrixAutoUpdate=!1,this._grip.visible=!1,this._grip.hasLinearVelocity=!1,this._grip.linearVelocity=new N,this._grip.hasAngularVelocity=!1,this._grip.angularVelocity=new N,this._grip.eventsEnabled=!1),this._grip}dispatchEvent(e){return this._targetRay!==null&&this._targetRay.dispatchEvent(e),this._grip!==null&&this._grip.dispatchEvent(e),this._hand!==null&&this._hand.dispatchEvent(e),this}connect(e){if(e&&e.hand){let t=this._hand;if(t)for(let n of e.hand.values())this._getHandJoint(t,n)}return this.dispatchEvent({type:"connected",data:e}),this}disconnect(e){return this.dispatchEvent({type:"disconnected",data:e}),this._targetRay!==null&&(this._targetRay.visible=!1),this._grip!==null&&(this._grip.visible=!1),this._hand!==null&&(this._hand.visible=!1),this}update(e,t,n){let s=null,r=null,a=null,o=this._targetRay,c=this._grip,l=this._hand;if(e&&t.session.visibilityState!=="visible-blurred"){if(l&&e.hand){a=!0;for(let M of e.hand.values()){let m=t.getJointPose(M,n),d=this._getHandJoint(l,M);m!==null&&(d.matrix.fromArray(m.transform.matrix),d.matrix.decompose(d.position,d.rotation,d.scale),d.matrixWorldNeedsUpdate=!0,d.jointRadius=m.radius),d.visible=m!==null}let u=l.joints["index-finger-tip"],f=l.joints["thumb-tip"],h=u.position.distanceTo(f.position),g=.02,_=.005;l.inputState.pinching&&h>g+_?(l.inputState.pinching=!1,this.dispatchEvent({type:"pinchend",handedness:e.handedness,target:this})):!l.inputState.pinching&&h<=g-_&&(l.inputState.pinching=!0,this.dispatchEvent({type:"pinchstart",handedness:e.handedness,target:this}))}else c!==null&&e.gripSpace&&(r=t.getPose(e.gripSpace,n),r!==null&&(c.matrix.fromArray(r.transform.matrix),c.matrix.decompose(c.position,c.rotation,c.scale),c.matrixWorldNeedsUpdate=!0,r.linearVelocity?(c.hasLinearVelocity=!0,c.linearVelocity.copy(r.linearVelocity)):c.hasLinearVelocity=!1,r.angularVelocity?(c.hasAngularVelocity=!0,c.angularVelocity.copy(r.angularVelocity)):c.hasAngularVelocity=!1,c.eventsEnabled&&c.dispatchEvent({type:"gripUpdated",data:e,target:this})));o!==null&&(s=t.getPose(e.targetRaySpace,n),s===null&&r!==null&&(s=r),s!==null&&(o.matrix.fromArray(s.transform.matrix),o.matrix.decompose(o.position,o.rotation,o.scale),o.matrixWorldNeedsUpdate=!0,s.linearVelocity?(o.hasLinearVelocity=!0,o.linearVelocity.copy(s.linearVelocity)):o.hasLinearVelocity=!1,s.angularVelocity?(o.hasAngularVelocity=!0,o.angularVelocity.copy(s.angularVelocity)):o.hasAngularVelocity=!1,this.dispatchEvent(fc)))}return o!==null&&(o.visible=s!==null),c!==null&&(c.visible=r!==null),l!==null&&(l.visible=a!==null),this}_getHandJoint(e,t){if(e.joints[t.jointName]===void 0){let n=new hn;n.matrixAutoUpdate=!1,n.visible=!1,e.joints[t.jointName]=n,e.add(n)}return e.joints[t.jointName]}},gl={aliceblue:15792383,antiquewhite:16444375,aqua:65535,aquamarine:8388564,azure:15794175,beige:16119260,bisque:16770244,black:0,blanchedalmond:16772045,blue:255,blueviolet:9055202,brown:10824234,burlywood:14596231,cadetblue:6266528,chartreuse:8388352,chocolate:13789470,coral:16744272,cornflowerblue:6591981,cornsilk:16775388,crimson:14423100,cyan:65535,darkblue:139,darkcyan:35723,darkgoldenrod:12092939,darkgray:11119017,darkgreen:25600,darkgrey:11119017,darkkhaki:12433259,darkmagenta:9109643,darkolivegreen:5597999,darkorange:16747520,darkorchid:10040012,darkred:9109504,darksalmon:15308410,darkseagreen:9419919,darkslateblue:4734347,darkslategray:3100495,darkslategrey:3100495,darkturquoise:52945,darkviolet:9699539,deeppink:16716947,deepskyblue:49151,dimgray:6908265,dimgrey:6908265,dodgerblue:2003199,firebrick:11674146,floralwhite:16775920,forestgreen:2263842,fuchsia:16711935,gainsboro:14474460,ghostwhite:16316671,gold:16766720,goldenrod:14329120,gray:8421504,green:32768,greenyellow:11403055,grey:8421504,honeydew:15794160,hotpink:16738740,indianred:13458524,indigo:4915330,ivory:16777200,khaki:15787660,lavender:15132410,lavenderblush:16773365,lawngreen:8190976,lemonchiffon:16775885,lightblue:11393254,lightcoral:15761536,lightcyan:14745599,lightgoldenrodyellow:16448210,lightgray:13882323,lightgreen:9498256,lightgrey:13882323,lightpink:16758465,lightsalmon:16752762,lightseagreen:2142890,lightskyblue:8900346,lightslategray:7833753,lightslategrey:7833753,lightsteelblue:11584734,lightyellow:16777184,lime:65280,limegreen:3329330,linen:16445670,magenta:16711935,maroon:8388608,mediumaquamarine:6737322,mediumblue:205,mediumorchid:12211667,mediumpurple:9662683,mediumseagreen:3978097,mediumslateblue:8087790,mediumspringgreen:64154,mediumturquoise:4772300,mediumvioletred:13047173,midnightblue:1644912,mintcream:16121850,mistyrose:16770273,moccasin:16770229,navajowhite:16768685,navy:128,oldlace:16643558,olive:8421376,olivedrab:7048739,orange:16753920,orangered:16729344,orchid:14315734,palegoldenrod:15657130,palegreen:10025880,paleturquoise:11529966,palevioletred:14381203,papayawhip:16773077,peachpuff:16767673,peru:13468991,pink:16761035,plum:14524637,powderblue:11591910,purple:8388736,rebeccapurple:6697881,red:16711680,rosybrown:12357519,royalblue:4286945,saddlebrown:9127187,salmon:16416882,sandybrown:16032864,seagreen:3050327,seashell:16774638,sienna:10506797,silver:12632256,skyblue:8900331,slateblue:6970061,slategray:7372944,slategrey:7372944,snow:16775930,springgreen:65407,steelblue:4620980,tan:13808780,teal:32896,thistle:14204888,tomato:16737095,turquoise:4251856,violet:15631086,wheat:16113331,white:16777215,whitesmoke:16119285,yellow:16776960,yellowgreen:10145074},In={h:0,s:0,l:0},Is={h:0,s:0,l:0};function z0(i,e,t){return t<0&&(t+=1),t>1&&(t-=1),t<1/6?i+(e-i)*6*t:t<1/2?e:t<2/3?i+(e-i)*6*(2/3-t):i}var Le=class{constructor(e,t,n){return this.isColor=!0,this.r=1,this.g=1,this.b=1,this.set(e,t,n)}set(e,t,n){if(t===void 0&&n===void 0){let s=e;s&&s.isColor?this.copy(s):typeof s=="number"?this.setHex(s):typeof s=="string"&&this.setStyle(s)}else this.setRGB(e,t,n);return this}setScalar(e){return this.r=e,this.g=e,this.b=e,this}setHex(e,t=Dt){return e=Math.floor(e),this.r=(e>>16&255)/255,this.g=(e>>8&255)/255,this.b=(e&255)/255,ze.colorSpaceToWorking(this,t),this}setRGB(e,t,n,s=ze.workingColorSpace){return this.r=e,this.g=t,this.b=n,ze.colorSpaceToWorking(this,s),this}setHSL(e,t,n,s=ze.workingColorSpace){if(e=ic(e,1),t=Ve(t,0,1),n=Ve(n,0,1),t===0)this.r=this.g=this.b=n;else{let r=n<=.5?n*(1+t):n+t-n*t,a=2*n-r;this.r=z0(a,r,e+1/3),this.g=z0(a,r,e),this.b=z0(a,r,e-1/3)}return ze.colorSpaceToWorking(this,s),this}setStyle(e,t=Dt){function n(r){r!==void 0&&parseFloat(r)<1&&we("Color: Alpha component of "+e+" will be ignored.")}let s;if(s=/^(\w+)\(([^\)]*)\)/.exec(e)){let r,a=s[1],o=s[2];switch(a){case"rgb":case"rgba":if(r=/^\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(r[4]),this.setRGB(Math.min(255,parseInt(r[1],10))/255,Math.min(255,parseInt(r[2],10))/255,Math.min(255,parseInt(r[3],10))/255,t);if(r=/^\s*(\d+)\%\s*,\s*(\d+)\%\s*,\s*(\d+)\%\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(r[4]),this.setRGB(Math.min(100,parseInt(r[1],10))/100,Math.min(100,parseInt(r[2],10))/100,Math.min(100,parseInt(r[3],10))/100,t);break;case"hsl":case"hsla":if(r=/^\s*(\d*\.?\d+)\s*,\s*(\d*\.?\d+)\%\s*,\s*(\d*\.?\d+)\%\s*(?:,\s*(\d*\.?\d+)\s*)?$/.exec(o))return n(r[4]),this.setHSL(parseFloat(r[1])/360,parseFloat(r[2])/100,parseFloat(r[3])/100,t);break;default:we("Color: Unknown color model "+e)}}else if(s=/^\#([A-Fa-f\d]+)$/.exec(e)){let r=s[1],a=r.length;if(a===3)return this.setRGB(parseInt(r.charAt(0),16)/15,parseInt(r.charAt(1),16)/15,parseInt(r.charAt(2),16)/15,t);if(a===6)return this.setHex(parseInt(r,16),t);we("Color: Invalid hex color "+e)}else if(e&&e.length>0)return this.setColorName(e,t);return this}setColorName(e,t=Dt){let n=gl[e.toLowerCase()];return n!==void 0?this.setHex(n,t):we("Color: Unknown color "+e),this}clone(){return new this.constructor(this.r,this.g,this.b)}copy(e){return this.r=e.r,this.g=e.g,this.b=e.b,this}copySRGBToLinear(e){return this.r=Sn(e.r),this.g=Sn(e.g),this.b=Sn(e.b),this}copyLinearToSRGB(e){return this.r=Ti(e.r),this.g=Ti(e.g),this.b=Ti(e.b),this}convertSRGBToLinear(){return this.copySRGBToLinear(this),this}convertLinearToSRGB(){return this.copyLinearToSRGB(this),this}getHex(e=Dt){return ze.workingToColorSpace(Ct.copy(this),e),Math.round(Ve(Ct.r*255,0,255))*65536+Math.round(Ve(Ct.g*255,0,255))*256+Math.round(Ve(Ct.b*255,0,255))}getHexString(e=Dt){return("000000"+this.getHex(e).toString(16)).slice(-6)}getHSL(e,t=ze.workingColorSpace){ze.workingToColorSpace(Ct.copy(this),t);let n=Ct.r,s=Ct.g,r=Ct.b,a=Math.max(n,s,r),o=Math.min(n,s,r),c,l,u=(o+a)/2;if(o===a)c=0,l=0;else{let f=a-o;switch(l=u<=.5?f/(a+o):f/(2-a-o),a){case n:c=(s-r)/f+(s<r?6:0);break;case s:c=(r-n)/f+2;break;case r:c=(n-s)/f+4;break}c/=6}return e.h=c,e.s=l,e.l=u,e}getRGB(e,t=ze.workingColorSpace){return ze.workingToColorSpace(Ct.copy(this),t),e.r=Ct.r,e.g=Ct.g,e.b=Ct.b,e}getStyle(e=Dt){ze.workingToColorSpace(Ct.copy(this),e);let t=Ct.r,n=Ct.g,s=Ct.b;return e!==Dt?`color(${e} ${t.toFixed(3)} ${n.toFixed(3)} ${s.toFixed(3)})`:`rgb(${Math.round(t*255)},${Math.round(n*255)},${Math.round(s*255)})`}offsetHSL(e,t,n){return this.getHSL(In),this.setHSL(In.h+e,In.s+t,In.l+n)}add(e){return this.r+=e.r,this.g+=e.g,this.b+=e.b,this}addColors(e,t){return this.r=e.r+t.r,this.g=e.g+t.g,this.b=e.b+t.b,this}addScalar(e){return this.r+=e,this.g+=e,this.b+=e,this}sub(e){return this.r=Math.max(0,this.r-e.r),this.g=Math.max(0,this.g-e.g),this.b=Math.max(0,this.b-e.b),this}multiply(e){return this.r*=e.r,this.g*=e.g,this.b*=e.b,this}multiplyScalar(e){return this.r*=e,this.g*=e,this.b*=e,this}lerp(e,t){return this.r+=(e.r-this.r)*t,this.g+=(e.g-this.g)*t,this.b+=(e.b-this.b)*t,this}lerpColors(e,t,n){return this.r=e.r+(t.r-e.r)*n,this.g=e.g+(t.g-e.g)*n,this.b=e.b+(t.b-e.b)*n,this}lerpHSL(e,t){this.getHSL(In),e.getHSL(Is);let n=D0(In.h,Is.h,t),s=D0(In.s,Is.s,t),r=D0(In.l,Is.l,t);return this.setHSL(n,s,r),this}setFromVector3(e){return this.r=e.x,this.g=e.y,this.b=e.z,this}applyMatrix3(e){let t=this.r,n=this.g,s=this.b,r=e.elements;return this.r=r[0]*t+r[3]*n+r[6]*s,this.g=r[1]*t+r[4]*n+r[7]*s,this.b=r[2]*t+r[5]*n+r[8]*s,this}equals(e){return e.r===this.r&&e.g===this.g&&e.b===this.b}fromArray(e,t=0){return this.r=e[t],this.g=e[t+1],this.b=e[t+2],this}toArray(e=[],t=0){return e[t]=this.r,e[t+1]=this.g,e[t+2]=this.b,e}fromBufferAttribute(e,t){return this.r=e.getX(t),this.g=e.getY(t),this.b=e.getZ(t),this}toJSON(){return this.getHex()}*[Symbol.iterator](){yield this.r,yield this.g,yield this.b}},Ct=new Le;Le.NAMES=gl;var Ki=class extends kt{constructor(){super(),this.isScene=!0,this.type="Scene",this.background=null,this.environment=null,this.fog=null,this.backgroundBlurriness=0,this.backgroundIntensity=1,this.backgroundRotation=new Bn,this.environmentIntensity=1,this.environmentRotation=new Bn,this.overrideMaterial=null,typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("observe",{detail:this}))}copy(e,t){return super.copy(e,t),e.background!==null&&(this.background=e.background.clone()),e.environment!==null&&(this.environment=e.environment.clone()),e.fog!==null&&(this.fog=e.fog.clone()),this.backgroundBlurriness=e.backgroundBlurriness,this.backgroundIntensity=e.backgroundIntensity,this.backgroundRotation.copy(e.backgroundRotation),this.environmentIntensity=e.environmentIntensity,this.environmentRotation.copy(e.environmentRotation),e.overrideMaterial!==null&&(this.overrideMaterial=e.overrideMaterial.clone()),this.matrixAutoUpdate=e.matrixAutoUpdate,this}toJSON(e){let t=super.toJSON(e);return this.fog!==null&&(t.object.fog=this.fog.toJSON()),this.backgroundBlurriness>0&&(t.object.backgroundBlurriness=this.backgroundBlurriness),this.backgroundIntensity!==1&&(t.object.backgroundIntensity=this.backgroundIntensity),t.object.backgroundRotation=this.backgroundRotation.toArray(),this.environmentIntensity!==1&&(t.object.environmentIntensity=this.environmentIntensity),t.object.environmentRotation=this.environmentRotation.toArray(),t}},$t=new N,xn=new N,V0=new N,vn=new N,gi=new N,_i=new N,Eo=new N,k0=new N,G0=new N,H0=new N,W0=new tt,X0=new tt,q0=new tt,Fn=class i{constructor(e=new N,t=new N,n=new N){this.a=e,this.b=t,this.c=n}static getNormal(e,t,n,s){s.subVectors(n,t),$t.subVectors(e,t),s.cross($t);let r=s.lengthSq();return r>0?s.multiplyScalar(1/Math.sqrt(r)):s.set(0,0,0)}static getBarycoord(e,t,n,s,r){$t.subVectors(s,t),xn.subVectors(n,t),V0.subVectors(e,t);let a=$t.dot($t),o=$t.dot(xn),c=$t.dot(V0),l=xn.dot(xn),u=xn.dot(V0),f=a*l-o*o;if(f===0)return r.set(0,0,0),null;let h=1/f,g=(l*c-o*u)*h,_=(a*u-o*c)*h;return r.set(1-g-_,_,g)}static containsPoint(e,t,n,s){return this.getBarycoord(e,t,n,s,vn)===null?!1:vn.x>=0&&vn.y>=0&&vn.x+vn.y<=1}static getInterpolation(e,t,n,s,r,a,o,c){return this.getBarycoord(e,t,n,s,vn)===null?(c.x=0,c.y=0,"z"in c&&(c.z=0),"w"in c&&(c.w=0),null):(c.setScalar(0),c.addScaledVector(r,vn.x),c.addScaledVector(a,vn.y),c.addScaledVector(o,vn.z),c)}static getInterpolatedAttribute(e,t,n,s,r,a){return W0.setScalar(0),X0.setScalar(0),q0.setScalar(0),W0.fromBufferAttribute(e,t),X0.fromBufferAttribute(e,n),q0.fromBufferAttribute(e,s),a.setScalar(0),a.addScaledVector(W0,r.x),a.addScaledVector(X0,r.y),a.addScaledVector(q0,r.z),a}static isFrontFacing(e,t,n,s){return $t.subVectors(n,t),xn.subVectors(e,t),$t.cross(xn).dot(s)<0}set(e,t,n){return this.a.copy(e),this.b.copy(t),this.c.copy(n),this}setFromPointsAndIndices(e,t,n,s){return this.a.copy(e[t]),this.b.copy(e[n]),this.c.copy(e[s]),this}setFromAttributeAndIndices(e,t,n,s){return this.a.fromBufferAttribute(e,t),this.b.fromBufferAttribute(e,n),this.c.fromBufferAttribute(e,s),this}clone(){return new this.constructor().copy(this)}copy(e){return this.a.copy(e.a),this.b.copy(e.b),this.c.copy(e.c),this}getArea(){return $t.subVectors(this.c,this.b),xn.subVectors(this.a,this.b),$t.cross(xn).length()*.5}getMidpoint(e){return e.addVectors(this.a,this.b).add(this.c).multiplyScalar(1/3)}getNormal(e){return i.getNormal(this.a,this.b,this.c,e)}getPlane(e){return e.setFromCoplanarPoints(this.a,this.b,this.c)}getBarycoord(e,t){return i.getBarycoord(e,this.a,this.b,this.c,t)}getInterpolation(e,t,n,s,r){return i.getInterpolation(e,this.a,this.b,this.c,t,n,s,r)}containsPoint(e){return i.containsPoint(e,this.a,this.b,this.c)}isFrontFacing(e){return i.isFrontFacing(this.a,this.b,this.c,e)}intersectsBox(e){return e.intersectsTriangle(this)}closestPointToPoint(e,t){let n=this.a,s=this.b,r=this.c,a,o;gi.subVectors(s,n),_i.subVectors(r,n),k0.subVectors(e,n);let c=gi.dot(k0),l=_i.dot(k0);if(c<=0&&l<=0)return t.copy(n);G0.subVectors(e,s);let u=gi.dot(G0),f=_i.dot(G0);if(u>=0&&f<=u)return t.copy(s);let h=c*f-u*l;if(h<=0&&c>=0&&u<=0)return a=c/(c-u),t.copy(n).addScaledVector(gi,a);H0.subVectors(e,r);let g=gi.dot(H0),_=_i.dot(H0);if(_>=0&&g<=_)return t.copy(r);let M=g*l-c*_;if(M<=0&&l>=0&&_<=0)return o=l/(l-_),t.copy(n).addScaledVector(_i,o);let m=u*_-g*f;if(m<=0&&f-u>=0&&g-_>=0)return Eo.subVectors(r,s),o=(f-u)/(f-u+(g-_)),t.copy(s).addScaledVector(Eo,o);let d=1/(m+M+h);return a=M*d,o=h*d,t.copy(n).addScaledVector(gi,a).addScaledVector(_i,o)}equals(e){return e.a.equals(this.a)&&e.b.equals(this.b)&&e.c.equals(this.c)}},zn=class{constructor(e=new N(1/0,1/0,1/0),t=new N(-1/0,-1/0,-1/0)){this.isBox3=!0,this.min=e,this.max=t}set(e,t){return this.min.copy(e),this.max.copy(t),this}setFromArray(e){this.makeEmpty();for(let t=0,n=e.length;t<n;t+=3)this.expandByPoint(Kt.fromArray(e,t));return this}setFromBufferAttribute(e){this.makeEmpty();for(let t=0,n=e.count;t<n;t++)this.expandByPoint(Kt.fromBufferAttribute(e,t));return this}setFromPoints(e){this.makeEmpty();for(let t=0,n=e.length;t<n;t++)this.expandByPoint(e[t]);return this}setFromCenterAndSize(e,t){let n=Kt.copy(t).multiplyScalar(.5);return this.min.copy(e).sub(n),this.max.copy(e).add(n),this}setFromObject(e,t=!1){return this.makeEmpty(),this.expandByObject(e,t)}clone(){return new this.constructor().copy(this)}copy(e){return this.min.copy(e.min),this.max.copy(e.max),this}makeEmpty(){return this.min.x=this.min.y=this.min.z=1/0,this.max.x=this.max.y=this.max.z=-1/0,this}isEmpty(){return this.max.x<this.min.x||this.max.y<this.min.y||this.max.z<this.min.z}getCenter(e){return this.isEmpty()?e.set(0,0,0):e.addVectors(this.min,this.max).multiplyScalar(.5)}getSize(e){return this.isEmpty()?e.set(0,0,0):e.subVectors(this.max,this.min)}expandByPoint(e){return this.min.min(e),this.max.max(e),this}expandByVector(e){return this.min.sub(e),this.max.add(e),this}expandByScalar(e){return this.min.addScalar(-e),this.max.addScalar(e),this}expandByObject(e,t=!1){e.updateWorldMatrix(!1,!1);let n=e.geometry;if(n!==void 0){let r=n.getAttribute("position");if(t===!0&&r!==void 0&&e.isInstancedMesh!==!0)for(let a=0,o=r.count;a<o;a++)e.isMesh===!0?e.getVertexPosition(a,Kt):Kt.fromBufferAttribute(r,a),Kt.applyMatrix4(e.matrixWorld),this.expandByPoint(Kt);else e.boundingBox!==void 0?(e.boundingBox===null&&e.computeBoundingBox(),Ls.copy(e.boundingBox)):(n.boundingBox===null&&n.computeBoundingBox(),Ls.copy(n.boundingBox)),Ls.applyMatrix4(e.matrixWorld),this.union(Ls)}let s=e.children;for(let r=0,a=s.length;r<a;r++)this.expandByObject(s[r],t);return this}containsPoint(e){return e.x>=this.min.x&&e.x<=this.max.x&&e.y>=this.min.y&&e.y<=this.max.y&&e.z>=this.min.z&&e.z<=this.max.z}containsBox(e){return this.min.x<=e.min.x&&e.max.x<=this.max.x&&this.min.y<=e.min.y&&e.max.y<=this.max.y&&this.min.z<=e.min.z&&e.max.z<=this.max.z}getParameter(e,t){return t.set((e.x-this.min.x)/(this.max.x-this.min.x),(e.y-this.min.y)/(this.max.y-this.min.y),(e.z-this.min.z)/(this.max.z-this.min.z))}intersectsBox(e){return e.max.x>=this.min.x&&e.min.x<=this.max.x&&e.max.y>=this.min.y&&e.min.y<=this.max.y&&e.max.z>=this.min.z&&e.min.z<=this.max.z}intersectsSphere(e){return this.clampPoint(e.center,Kt),Kt.distanceToSquared(e.center)<=e.radius*e.radius}intersectsPlane(e){let t,n;return e.normal.x>0?(t=e.normal.x*this.min.x,n=e.normal.x*this.max.x):(t=e.normal.x*this.max.x,n=e.normal.x*this.min.x),e.normal.y>0?(t+=e.normal.y*this.min.y,n+=e.normal.y*this.max.y):(t+=e.normal.y*this.max.y,n+=e.normal.y*this.min.y),e.normal.z>0?(t+=e.normal.z*this.min.z,n+=e.normal.z*this.max.z):(t+=e.normal.z*this.max.z,n+=e.normal.z*this.min.z),t<=-e.constant&&n>=-e.constant}intersectsTriangle(e){if(this.isEmpty())return!1;this.getCenter(ki),Ds.subVectors(this.max,ki),xi.subVectors(e.a,ki),vi.subVectors(e.b,ki),yi.subVectors(e.c,ki),Ln.subVectors(vi,xi),Dn.subVectors(yi,vi),$n.subVectors(xi,yi);let t=[0,-Ln.z,Ln.y,0,-Dn.z,Dn.y,0,-$n.z,$n.y,Ln.z,0,-Ln.x,Dn.z,0,-Dn.x,$n.z,0,-$n.x,-Ln.y,Ln.x,0,-Dn.y,Dn.x,0,-$n.y,$n.x,0];return!Y0(t,xi,vi,yi,Ds)||(t=[1,0,0,0,1,0,0,0,1],!Y0(t,xi,vi,yi,Ds))?!1:(Us.crossVectors(Ln,Dn),t=[Us.x,Us.y,Us.z],Y0(t,xi,vi,yi,Ds))}clampPoint(e,t){return t.copy(e).clamp(this.min,this.max)}distanceToPoint(e){return this.clampPoint(e,Kt).distanceTo(e)}getBoundingSphere(e){return this.isEmpty()?e.makeEmpty():(this.getCenter(e.center),e.radius=this.getSize(Kt).length()*.5),e}intersect(e){return this.min.max(e.min),this.max.min(e.max),this.isEmpty()&&this.makeEmpty(),this}union(e){return this.min.min(e.min),this.max.max(e.max),this}applyMatrix4(e){return this.isEmpty()?this:(yn[0].set(this.min.x,this.min.y,this.min.z).applyMatrix4(e),yn[1].set(this.min.x,this.min.y,this.max.z).applyMatrix4(e),yn[2].set(this.min.x,this.max.y,this.min.z).applyMatrix4(e),yn[3].set(this.min.x,this.max.y,this.max.z).applyMatrix4(e),yn[4].set(this.max.x,this.min.y,this.min.z).applyMatrix4(e),yn[5].set(this.max.x,this.min.y,this.max.z).applyMatrix4(e),yn[6].set(this.max.x,this.max.y,this.min.z).applyMatrix4(e),yn[7].set(this.max.x,this.max.y,this.max.z).applyMatrix4(e),this.setFromPoints(yn),this)}translate(e){return this.min.add(e),this.max.add(e),this}equals(e){return e.min.equals(this.min)&&e.max.equals(this.max)}toJSON(){return{min:this.min.toArray(),max:this.max.toArray()}}fromJSON(e){return this.min.fromArray(e.min),this.max.fromArray(e.max),this}},yn=[new N,new N,new N,new N,new N,new N,new N,new N],Kt=new N,Ls=new zn,xi=new N,vi=new N,yi=new N,Ln=new N,Dn=new N,$n=new N,ki=new N,Ds=new N,Us=new N,Kn=new N;function Y0(i,e,t,n,s){for(let r=0,a=i.length-3;r<=a;r+=3){Kn.fromArray(i,r);let o=s.x*Math.abs(Kn.x)+s.y*Math.abs(Kn.y)+s.z*Math.abs(Kn.z),c=e.dot(Kn),l=t.dot(Kn),u=n.dot(Kn);if(Math.max(-Math.max(c,l,u),Math.min(c,l,u))>o)return!1}return!0}var pt=new N,Ns=new Re,pc=0,Pt=class extends dn{constructor(e,t,n=!1){if(super(),Array.isArray(e))throw new TypeError("THREE.BufferAttribute: array should be a Typed Array.");this.isBufferAttribute=!0,Object.defineProperty(this,"id",{value:pc++}),this.name="",this.array=e,this.itemSize=t,this.count=e!==void 0?e.length/t:0,this.normalized=n,this.usage=aa,this.updateRanges=[],this.gpuType=tn,this.version=0}onUploadCallback(){}set needsUpdate(e){e===!0&&this.version++}setUsage(e){return this.usage=e,this}addUpdateRange(e,t){this.updateRanges.push({start:e,count:t})}clearUpdateRanges(){this.updateRanges.length=0}copy(e){return this.name=e.name,this.array=new e.array.constructor(e.array),this.itemSize=e.itemSize,this.count=e.count,this.normalized=e.normalized,this.usage=e.usage,this.gpuType=e.gpuType,this}copyAt(e,t,n){e*=this.itemSize,n*=t.itemSize;for(let s=0,r=this.itemSize;s<r;s++)this.array[e+s]=t.array[n+s];return this}copyArray(e){return this.array.set(e),this}applyMatrix3(e){if(this.itemSize===2)for(let t=0,n=this.count;t<n;t++)Ns.fromBufferAttribute(this,t),Ns.applyMatrix3(e),this.setXY(t,Ns.x,Ns.y);else if(this.itemSize===3)for(let t=0,n=this.count;t<n;t++)pt.fromBufferAttribute(this,t),pt.applyMatrix3(e),this.setXYZ(t,pt.x,pt.y,pt.z);return this}applyMatrix4(e){for(let t=0,n=this.count;t<n;t++)pt.fromBufferAttribute(this,t),pt.applyMatrix4(e),this.setXYZ(t,pt.x,pt.y,pt.z);return this}applyNormalMatrix(e){for(let t=0,n=this.count;t<n;t++)pt.fromBufferAttribute(this,t),pt.applyNormalMatrix(e),this.setXYZ(t,pt.x,pt.y,pt.z);return this}transformDirection(e){for(let t=0,n=this.count;t<n;t++)pt.fromBufferAttribute(this,t),pt.transformDirection(e),this.setXYZ(t,pt.x,pt.y,pt.z);return this}set(e,t=0){return this.array.set(e,t),this}getComponent(e,t){let n=this.array[e*this.itemSize+t];return this.normalized&&(n=zi(n,this.array)),n}setComponent(e,t,n){return this.normalized&&(n=Ot(n,this.array)),this.array[e*this.itemSize+t]=n,this}getX(e){let t=this.array[e*this.itemSize];return this.normalized&&(t=zi(t,this.array)),t}setX(e,t){return this.normalized&&(t=Ot(t,this.array)),this.array[e*this.itemSize]=t,this}getY(e){let t=this.array[e*this.itemSize+1];return this.normalized&&(t=zi(t,this.array)),t}setY(e,t){return this.normalized&&(t=Ot(t,this.array)),this.array[e*this.itemSize+1]=t,this}getZ(e){let t=this.array[e*this.itemSize+2];return this.normalized&&(t=zi(t,this.array)),t}setZ(e,t){return this.normalized&&(t=Ot(t,this.array)),this.array[e*this.itemSize+2]=t,this}getW(e){let t=this.array[e*this.itemSize+3];return this.normalized&&(t=zi(t,this.array)),t}setW(e,t){return this.normalized&&(t=Ot(t,this.array)),this.array[e*this.itemSize+3]=t,this}setXY(e,t,n){return e*=this.itemSize,this.normalized&&(t=Ot(t,this.array),n=Ot(n,this.array)),this.array[e+0]=t,this.array[e+1]=n,this}setXYZ(e,t,n,s){return e*=this.itemSize,this.normalized&&(t=Ot(t,this.array),n=Ot(n,this.array),s=Ot(s,this.array)),this.array[e+0]=t,this.array[e+1]=n,this.array[e+2]=s,this}setXYZW(e,t,n,s,r){return e*=this.itemSize,this.normalized&&(t=Ot(t,this.array),n=Ot(n,this.array),s=Ot(s,this.array),r=Ot(r,this.array)),this.array[e+0]=t,this.array[e+1]=n,this.array[e+2]=s,this.array[e+3]=r,this}onUpload(e){return this.onUploadCallback=e,this}clone(){return new this.constructor(this.array,this.itemSize).copy(this)}toJSON(){let e={itemSize:this.itemSize,type:this.array.constructor.name,array:Array.from(this.array),normalized:this.normalized};return this.name!==""&&(e.name=this.name),this.usage!==aa&&(e.usage=this.usage),e}dispose(){this.dispatchEvent({type:"dispose"})}};var Qi=class extends Pt{constructor(e,t,n){super(new Uint16Array(e),t,n)}};var ji=class extends Pt{constructor(e,t,n){super(new Uint32Array(e),t,n)}};var ht=class extends Pt{constructor(e,t,n){super(new Float32Array(e),t,n)}},mc=new zn,Gi=new N,Z0=new N,ii=class{constructor(e=new N,t=-1){this.isSphere=!0,this.center=e,this.radius=t}set(e,t){return this.center.copy(e),this.radius=t,this}setFromPoints(e,t){let n=this.center;t!==void 0?n.copy(t):mc.setFromPoints(e).getCenter(n);let s=0;for(let r=0,a=e.length;r<a;r++)s=Math.max(s,n.distanceToSquared(e[r]));return this.radius=Math.sqrt(s),this}copy(e){return this.center.copy(e.center),this.radius=e.radius,this}isEmpty(){return this.radius<0}makeEmpty(){return this.center.set(0,0,0),this.radius=-1,this}containsPoint(e){return e.distanceToSquared(this.center)<=this.radius*this.radius}distanceToPoint(e){return e.distanceTo(this.center)-this.radius}intersectsSphere(e){let t=this.radius+e.radius;return e.center.distanceToSquared(this.center)<=t*t}intersectsBox(e){return e.intersectsSphere(this)}intersectsPlane(e){return Math.abs(e.distanceToPoint(this.center))<=this.radius}clampPoint(e,t){let n=this.center.distanceToSquared(e);return t.copy(e),n>this.radius*this.radius&&(t.sub(this.center).normalize(),t.multiplyScalar(this.radius).add(this.center)),t}getBoundingBox(e){return this.isEmpty()?(e.makeEmpty(),e):(e.set(this.center,this.center),e.expandByScalar(this.radius),e)}applyMatrix4(e){return this.center.applyMatrix4(e),this.radius=this.radius*e.getMaxScaleOnAxis(),this}translate(e){return this.center.add(e),this}expandByPoint(e){if(this.isEmpty())return this.center.copy(e),this.radius=0,this;Gi.subVectors(e,this.center);let t=Gi.lengthSq();if(t>this.radius*this.radius){let n=Math.sqrt(t),s=(n-this.radius)*.5;this.center.addScaledVector(Gi,s/n),this.radius+=s}return this}union(e){return e.isEmpty()?this:this.isEmpty()?(this.copy(e),this):(this.center.equals(e.center)===!0?this.radius=Math.max(this.radius,e.radius):(Z0.subVectors(e.center,this.center).setLength(e.radius),this.expandByPoint(Gi.copy(e.center).add(Z0)),this.expandByPoint(Gi.copy(e.center).sub(Z0))),this)}equals(e){return e.center.equals(this.center)&&e.radius===this.radius}clone(){return new this.constructor().copy(this)}toJSON(){return{radius:this.radius,center:this.center.toArray()}}fromJSON(e){return this.radius=e.radius,this.center.fromArray(e.center),this}},gc=0,Xt=new at,J0=new kt,Mi=new N,Vt=new zn,Hi=new zn,yt=new N,Tt=class i extends dn{constructor(){super(),this.isBufferGeometry=!0,Object.defineProperty(this,"id",{value:gc++}),this.uuid=Ss(),this.name="",this.type="BufferGeometry",this.index=null,this.indirect=null,this.indirectOffset=0,this.attributes={},this.morphAttributes={},this.morphTargetsRelative=!1,this.groups=[],this.boundingBox=null,this.boundingSphere=null,this.drawRange={start:0,count:1/0},this.userData={},this._transformed=!1}getIndex(){return this.index}setIndex(e){return Array.isArray(e)?this.index=new(tc(e)?ji:Qi)(e,1):this.index=e,this}setIndirect(e,t=0){return this.indirect=e,this.indirectOffset=t,this}getIndirect(){return this.indirect}getAttribute(e){return this.attributes[e]}setAttribute(e,t){return this.attributes[e]=t,this}deleteAttribute(e){return delete this.attributes[e],this}hasAttribute(e){return this.attributes[e]!==void 0}addGroup(e,t,n=0){this.groups.push({start:e,count:t,materialIndex:n})}clearGroups(){this.groups=[]}setDrawRange(e,t){this.drawRange.start=e,this.drawRange.count=t}applyMatrix4(e){let t=this.attributes.position;t!==void 0&&(t.applyMatrix4(e),t.needsUpdate=!0);let n=this.attributes.normal;if(n!==void 0){let r=new Ie().getNormalMatrix(e);n.applyNormalMatrix(r),n.needsUpdate=!0}let s=this.attributes.tangent;return s!==void 0&&(s.transformDirection(e),s.needsUpdate=!0),this.boundingBox!==null&&this.computeBoundingBox(),this.boundingSphere!==null&&this.computeBoundingSphere(),this._transformed=!0,this}applyQuaternion(e){return Xt.makeRotationFromQuaternion(e),this.applyMatrix4(Xt),this}rotateX(e){return Xt.makeRotationX(e),this.applyMatrix4(Xt),this}rotateY(e){return Xt.makeRotationY(e),this.applyMatrix4(Xt),this}rotateZ(e){return Xt.makeRotationZ(e),this.applyMatrix4(Xt),this}translate(e,t,n){return Xt.makeTranslation(e,t,n),this.applyMatrix4(Xt),this}scale(e,t,n){return Xt.makeScale(e,t,n),this.applyMatrix4(Xt),this}lookAt(e){return J0.lookAt(e),J0.updateMatrix(),this.applyMatrix4(J0.matrix),this}center(){return this.computeBoundingBox(),this.boundingBox.getCenter(Mi).negate(),this.translate(Mi.x,Mi.y,Mi.z),this}setFromPoints(e){let t=this.getAttribute("position");if(t===void 0){let n=[];for(let s=0,r=e.length;s<r;s++){let a=e[s];n.push(a.x,a.y,a.z||0)}this.setAttribute("position",new ht(n,3))}else{let n=Math.min(e.length,t.count);for(let s=0;s<n;s++){let r=e[s];t.setXYZ(s,r.x,r.y,r.z||0)}e.length>t.count&&we("BufferGeometry: Buffer size too small for points data. Use .dispose() and create a new geometry."),t.needsUpdate=!0}return this}computeBoundingBox(){this.boundingBox===null&&(this.boundingBox=new zn);let e=this.attributes.position,t=this.morphAttributes.position;if(e&&e.isGLBufferAttribute){Ce("BufferGeometry.computeBoundingBox(): GLBufferAttribute requires a manual bounding box.",this),this.boundingBox.set(new N(-1/0,-1/0,-1/0),new N(1/0,1/0,1/0));return}if(e!==void 0){if(this.boundingBox.setFromBufferAttribute(e),t)for(let n=0,s=t.length;n<s;n++){let r=t[n];Vt.setFromBufferAttribute(r),this.morphTargetsRelative?(yt.addVectors(this.boundingBox.min,Vt.min),this.boundingBox.expandByPoint(yt),yt.addVectors(this.boundingBox.max,Vt.max),this.boundingBox.expandByPoint(yt)):(this.boundingBox.expandByPoint(Vt.min),this.boundingBox.expandByPoint(Vt.max))}}else this.boundingBox.makeEmpty();(isNaN(this.boundingBox.min.x)||isNaN(this.boundingBox.min.y)||isNaN(this.boundingBox.min.z))&&Ce('BufferGeometry.computeBoundingBox(): Computed min/max have NaN values. The "position" attribute is likely to have NaN values.',this)}computeBoundingSphere(){this.boundingSphere===null&&(this.boundingSphere=new ii);let e=this.attributes.position,t=this.morphAttributes.position;if(e&&e.isGLBufferAttribute){Ce("BufferGeometry.computeBoundingSphere(): GLBufferAttribute requires a manual bounding sphere.",this),this.boundingSphere.set(new N,1/0);return}if(e){let n=this.boundingSphere.center;if(Vt.setFromBufferAttribute(e),t)for(let r=0,a=t.length;r<a;r++){let o=t[r];Hi.setFromBufferAttribute(o),this.morphTargetsRelative?(yt.addVectors(Vt.min,Hi.min),Vt.expandByPoint(yt),yt.addVectors(Vt.max,Hi.max),Vt.expandByPoint(yt)):(Vt.expandByPoint(Hi.min),Vt.expandByPoint(Hi.max))}Vt.getCenter(n);let s=0;for(let r=0,a=e.count;r<a;r++)yt.fromBufferAttribute(e,r),s=Math.max(s,n.distanceToSquared(yt));if(t)for(let r=0,a=t.length;r<a;r++){let o=t[r],c=this.morphTargetsRelative;for(let l=0,u=o.count;l<u;l++)yt.fromBufferAttribute(o,l),c&&(Mi.fromBufferAttribute(e,l),yt.add(Mi)),s=Math.max(s,n.distanceToSquared(yt))}this.boundingSphere.radius=Math.sqrt(s),isNaN(this.boundingSphere.radius)&&Ce('BufferGeometry.computeBoundingSphere(): Computed radius is NaN. The "position" attribute is likely to have NaN values.',this)}}computeTangents(){let e=this.index,t=this.attributes;if(e===null||t.position===void 0||t.normal===void 0||t.uv===void 0){Ce("BufferGeometry: .computeTangents() failed. Missing required attributes (index, position, normal or uv)");return}let n=t.position,s=t.normal,r=t.uv,a=this.getAttribute("tangent");(a===void 0||a.count!==n.count)&&(a=new Pt(new Float32Array(4*n.count),4),this.setAttribute("tangent",a));let o=[],c=[];for(let x=0;x<n.count;x++)o[x]=new N,c[x]=new N;let l=new N,u=new N,f=new N,h=new Re,g=new Re,_=new Re,M=new N,m=new N;function d(x,T,I){l.fromBufferAttribute(n,x),u.fromBufferAttribute(n,T),f.fromBufferAttribute(n,I),h.fromBufferAttribute(r,x),g.fromBufferAttribute(r,T),_.fromBufferAttribute(r,I),u.sub(l),f.sub(l),g.sub(h),_.sub(h);let R=1/(g.x*_.y-_.x*g.y);isFinite(R)&&(M.copy(u).multiplyScalar(_.y).addScaledVector(f,-g.y).multiplyScalar(R),m.copy(f).multiplyScalar(g.x).addScaledVector(u,-_.x).multiplyScalar(R),o[x].add(M),o[T].add(M),o[I].add(M),c[x].add(m),c[T].add(m),c[I].add(m))}let A=this.groups;A.length===0&&(A=[{start:0,count:e.count}]);for(let x=0,T=A.length;x<T;++x){let I=A[x],R=I.start,F=I.count;for(let Y=R,Z=R+F;Y<Z;Y+=3)d(e.getX(Y+0),e.getX(Y+1),e.getX(Y+2))}let C=new N,y=new N,E=new N,b=new N;function w(x){E.fromBufferAttribute(s,x),b.copy(E);let T=o[x];C.copy(T),C.sub(E.multiplyScalar(E.dot(T))).normalize(),y.crossVectors(b,T);let R=y.dot(c[x])<0?-1:1;a.setXYZW(x,C.x,C.y,C.z,R)}for(let x=0,T=A.length;x<T;++x){let I=A[x],R=I.start,F=I.count;for(let Y=R,Z=R+F;Y<Z;Y+=3)w(e.getX(Y+0)),w(e.getX(Y+1)),w(e.getX(Y+2))}this._transformed=!0}computeVertexNormals(){let e=this.index,t=this.getAttribute("position");if(t!==void 0){let n=this.getAttribute("normal");if(n===void 0||n.count!==t.count)n=new Pt(new Float32Array(t.count*3),3),this.setAttribute("normal",n);else for(let h=0,g=n.count;h<g;h++)n.setXYZ(h,0,0,0);let s=new N,r=new N,a=new N,o=new N,c=new N,l=new N,u=new N,f=new N;if(e)for(let h=0,g=e.count;h<g;h+=3){let _=e.getX(h+0),M=e.getX(h+1),m=e.getX(h+2);s.fromBufferAttribute(t,_),r.fromBufferAttribute(t,M),a.fromBufferAttribute(t,m),u.subVectors(a,r),f.subVectors(s,r),u.cross(f),o.fromBufferAttribute(n,_),c.fromBufferAttribute(n,M),l.fromBufferAttribute(n,m),o.add(u),c.add(u),l.add(u),n.setXYZ(_,o.x,o.y,o.z),n.setXYZ(M,c.x,c.y,c.z),n.setXYZ(m,l.x,l.y,l.z)}else for(let h=0,g=t.count;h<g;h+=3)s.fromBufferAttribute(t,h+0),r.fromBufferAttribute(t,h+1),a.fromBufferAttribute(t,h+2),u.subVectors(a,r),f.subVectors(s,r),u.cross(f),n.setXYZ(h+0,u.x,u.y,u.z),n.setXYZ(h+1,u.x,u.y,u.z),n.setXYZ(h+2,u.x,u.y,u.z);this.normalizeNormals(),n.needsUpdate=!0}}normalizeNormals(){let e=this.attributes.normal;for(let t=0,n=e.count;t<n;t++)yt.fromBufferAttribute(e,t),yt.normalize(),e.setXYZ(t,yt.x,yt.y,yt.z)}toNonIndexed(){function e(o,c){let l=o.array,u=o.itemSize,f=o.normalized,h=new l.constructor(c.length*u),g=0,_=0;for(let M=0,m=c.length;M<m;M++){o.isInterleavedBufferAttribute?g=c[M]*o.data.stride+o.offset:g=c[M]*u;for(let d=0;d<u;d++)h[_++]=l[g++]}return new Pt(h,u,f)}if(this.index===null)return we("BufferGeometry.toNonIndexed(): BufferGeometry is already non-indexed."),this;let t=new i,n=this.index.array,s=this.attributes;for(let o in s){let c=s[o],l=e(c,n);t.setAttribute(o,l)}let r=this.morphAttributes;for(let o in r){let c=[],l=r[o];for(let u=0,f=l.length;u<f;u++){let h=l[u],g=e(h,n);c.push(g)}t.morphAttributes[o]=c}t.morphTargetsRelative=this.morphTargetsRelative;let a=this.groups;for(let o=0,c=a.length;o<c;o++){let l=a[o];t.addGroup(l.start,l.count,l.materialIndex)}return t}toJSON(){let e={metadata:{version:4.7,type:"BufferGeometry",generator:"BufferGeometry.toJSON"}};if(e.uuid=this.uuid,e.type=this.parameters!==void 0&&this._transformed===!0?"BufferGeometry":this.type,this.name!==""&&(e.name=this.name),Object.keys(this.userData).length>0&&(e.userData=this.userData),this.parameters!==void 0&&this._transformed!==!0){let c=this.parameters;for(let l in c)c[l]!==void 0&&(e[l]=c[l]);return e}e.data={attributes:{}};let t=this.index;t!==null&&(e.data.index={type:t.array.constructor.name,array:Array.prototype.slice.call(t.array)});let n=this.attributes;for(let c in n){let l=n[c];e.data.attributes[c]=l.toJSON(e.data)}let s={},r=!1;for(let c in this.morphAttributes){let l=this.morphAttributes[c],u=[];for(let f=0,h=l.length;f<h;f++){let g=l[f];u.push(g.toJSON(e.data))}u.length>0&&(s[c]=u,r=!0)}r&&(e.data.morphAttributes=s,e.data.morphTargetsRelative=this.morphTargetsRelative);let a=this.groups;a.length>0&&(e.data.groups=JSON.parse(JSON.stringify(a)));let o=this.boundingSphere;return o!==null&&(e.data.boundingSphere=o.toJSON()),e}clone(){return new this.constructor().copy(this)}copy(e){this.index=null,this.attributes={},this.morphAttributes={},this.groups=[],this.boundingBox=null,this.boundingSphere=null;let t={};this.name=e.name;let n=e.index;n!==null&&this.setIndex(n.clone());let s=e.attributes;for(let l in s){let u=s[l];this.setAttribute(l,u.clone(t))}let r=e.morphAttributes;for(let l in r){let u=[],f=r[l];for(let h=0,g=f.length;h<g;h++)u.push(f[h].clone(t));this.morphAttributes[l]=u}this.morphTargetsRelative=e.morphTargetsRelative;let a=e.groups;for(let l=0,u=a.length;l<u;l++){let f=a[l];this.addGroup(f.start,f.count,f.materialIndex)}let o=e.boundingBox;o!==null&&(this.boundingBox=o.clone());let c=e.boundingSphere;return c!==null&&(this.boundingSphere=c.clone()),this.drawRange.start=e.drawRange.start,this.drawRange.count=e.drawRange.count,this.userData=e.userData,this._transformed=e._transformed,this}dispose(){this.dispatchEvent({type:"dispose"})}};var _c=0,Vn=class extends dn{constructor(){super(),this.isMaterial=!0,Object.defineProperty(this,"id",{value:_c++}),this.uuid=Ss(),this.name="",this.type="Material",this.blending=Tn,this.side=bn,this.vertexColors=!1,this.opacity=1,this.transparent=!1,this.alphaHash=!1,this.blendSrc=Qs,this.blendDst=js,this.blendEquation=On,this.blendSrcAlpha=null,this.blendDstAlpha=null,this.blendEquationAlpha=null,this.blendColor=new Le(0,0,0),this.blendAlpha=0,this.depthFunc=ni,this.depthTest=!0,this.depthWrite=!0,this.stencilWriteMask=255,this.stencilFunc=ra,this.stencilRef=0,this.stencilFuncMask=255,this.stencilFail=ei,this.stencilZFail=ei,this.stencilZPass=ei,this.stencilWrite=!1,this.clippingPlanes=null,this.clipIntersection=!1,this.clipShadows=!1,this.shadowSide=null,this.colorWrite=!0,this.precision=null,this.polygonOffset=!1,this.polygonOffsetFactor=0,this.polygonOffsetUnits=0,this.dithering=!1,this.alphaToCoverage=!1,this.premultipliedAlpha=!1,this.forceSinglePass=!1,this.allowOverride=!0,this.visible=!0,this.toneMapped=!0,this.userData={},this.version=0,this._alphaTest=0}get alphaTest(){return this._alphaTest}set alphaTest(e){this._alphaTest>0!=e>0&&this.version++,this._alphaTest=e}onBeforeRender(){}onBeforeCompile(){}customProgramCacheKey(){return this.onBeforeCompile.toString()}setValues(e){if(e!==void 0)for(let t in e){let n=e[t];if(n===void 0){we(`Material: parameter '${t}' has value of undefined.`);continue}let s=this[t];if(s===void 0){we(`Material: '${t}' is not a property of THREE.${this.type}.`);continue}s&&s.isColor?s.set(n):s&&s.isVector2&&n&&n.isVector2||s&&s.isEuler&&n&&n.isEuler||s&&s.isVector3&&n&&n.isVector3?s.copy(n):this[t]=n}}toJSON(e){let t=e===void 0||typeof e=="string";t&&(e={textures:{},images:{}});let n={metadata:{version:4.7,type:"Material",generator:"Material.toJSON"}};n.uuid=this.uuid,n.type=this.type,this.name!==""&&(n.name=this.name),this.color&&this.color.isColor&&(n.color=this.color.getHex()),this.roughness!==void 0&&(n.roughness=this.roughness),this.metalness!==void 0&&(n.metalness=this.metalness),this.sheen!==void 0&&(n.sheen=this.sheen),this.sheenColor&&this.sheenColor.isColor&&(n.sheenColor=this.sheenColor.getHex()),this.sheenRoughness!==void 0&&(n.sheenRoughness=this.sheenRoughness),this.emissive&&this.emissive.isColor&&(n.emissive=this.emissive.getHex()),this.emissiveIntensity!==void 0&&this.emissiveIntensity!==1&&(n.emissiveIntensity=this.emissiveIntensity),this.specular&&this.specular.isColor&&(n.specular=this.specular.getHex()),this.specularIntensity!==void 0&&(n.specularIntensity=this.specularIntensity),this.specularColor&&this.specularColor.isColor&&(n.specularColor=this.specularColor.getHex()),this.shininess!==void 0&&(n.shininess=this.shininess),this.clearcoat!==void 0&&(n.clearcoat=this.clearcoat),this.clearcoatRoughness!==void 0&&(n.clearcoatRoughness=this.clearcoatRoughness),this.clearcoatMap&&this.clearcoatMap.isTexture&&(n.clearcoatMap=this.clearcoatMap.toJSON(e).uuid),this.clearcoatRoughnessMap&&this.clearcoatRoughnessMap.isTexture&&(n.clearcoatRoughnessMap=this.clearcoatRoughnessMap.toJSON(e).uuid),this.clearcoatNormalMap&&this.clearcoatNormalMap.isTexture&&(n.clearcoatNormalMap=this.clearcoatNormalMap.toJSON(e).uuid,n.clearcoatNormalScale=this.clearcoatNormalScale.toArray()),this.sheenColorMap&&this.sheenColorMap.isTexture&&(n.sheenColorMap=this.sheenColorMap.toJSON(e).uuid),this.sheenRoughnessMap&&this.sheenRoughnessMap.isTexture&&(n.sheenRoughnessMap=this.sheenRoughnessMap.toJSON(e).uuid),this.dispersion!==void 0&&(n.dispersion=this.dispersion),this.iridescence!==void 0&&(n.iridescence=this.iridescence),this.iridescenceIOR!==void 0&&(n.iridescenceIOR=this.iridescenceIOR),this.iridescenceThicknessRange!==void 0&&(n.iridescenceThicknessRange=this.iridescenceThicknessRange),this.iridescenceMap&&this.iridescenceMap.isTexture&&(n.iridescenceMap=this.iridescenceMap.toJSON(e).uuid),this.iridescenceThicknessMap&&this.iridescenceThicknessMap.isTexture&&(n.iridescenceThicknessMap=this.iridescenceThicknessMap.toJSON(e).uuid),this.anisotropy!==void 0&&(n.anisotropy=this.anisotropy),this.anisotropyRotation!==void 0&&(n.anisotropyRotation=this.anisotropyRotation),this.anisotropyMap&&this.anisotropyMap.isTexture&&(n.anisotropyMap=this.anisotropyMap.toJSON(e).uuid),this.map&&this.map.isTexture&&(n.map=this.map.toJSON(e).uuid),this.matcap&&this.matcap.isTexture&&(n.matcap=this.matcap.toJSON(e).uuid),this.alphaMap&&this.alphaMap.isTexture&&(n.alphaMap=this.alphaMap.toJSON(e).uuid),this.lightMap&&this.lightMap.isTexture&&(n.lightMap=this.lightMap.toJSON(e).uuid,n.lightMapIntensity=this.lightMapIntensity),this.aoMap&&this.aoMap.isTexture&&(n.aoMap=this.aoMap.toJSON(e).uuid,n.aoMapIntensity=this.aoMapIntensity),this.bumpMap&&this.bumpMap.isTexture&&(n.bumpMap=this.bumpMap.toJSON(e).uuid,n.bumpScale=this.bumpScale),this.normalMap&&this.normalMap.isTexture&&(n.normalMap=this.normalMap.toJSON(e).uuid,n.normalMapType=this.normalMapType,n.normalScale=this.normalScale.toArray()),this.displacementMap&&this.displacementMap.isTexture&&(n.displacementMap=this.displacementMap.toJSON(e).uuid,n.displacementScale=this.displacementScale,n.displacementBias=this.displacementBias),this.roughnessMap&&this.roughnessMap.isTexture&&(n.roughnessMap=this.roughnessMap.toJSON(e).uuid),this.metalnessMap&&this.metalnessMap.isTexture&&(n.metalnessMap=this.metalnessMap.toJSON(e).uuid),this.emissiveMap&&this.emissiveMap.isTexture&&(n.emissiveMap=this.emissiveMap.toJSON(e).uuid),this.specularMap&&this.specularMap.isTexture&&(n.specularMap=this.specularMap.toJSON(e).uuid),this.specularIntensityMap&&this.specularIntensityMap.isTexture&&(n.specularIntensityMap=this.specularIntensityMap.toJSON(e).uuid),this.specularColorMap&&this.specularColorMap.isTexture&&(n.specularColorMap=this.specularColorMap.toJSON(e).uuid),this.envMap&&this.envMap.isTexture&&(n.envMap=this.envMap.toJSON(e).uuid,this.combine!==void 0&&(n.combine=this.combine)),this.envMapRotation!==void 0&&(n.envMapRotation=this.envMapRotation.toArray()),this.envMapIntensity!==void 0&&(n.envMapIntensity=this.envMapIntensity),this.reflectivity!==void 0&&(n.reflectivity=this.reflectivity),this.refractionRatio!==void 0&&(n.refractionRatio=this.refractionRatio),this.gradientMap&&this.gradientMap.isTexture&&(n.gradientMap=this.gradientMap.toJSON(e).uuid),this.transmission!==void 0&&(n.transmission=this.transmission),this.transmissionMap&&this.transmissionMap.isTexture&&(n.transmissionMap=this.transmissionMap.toJSON(e).uuid),this.thickness!==void 0&&(n.thickness=this.thickness),this.thicknessMap&&this.thicknessMap.isTexture&&(n.thicknessMap=this.thicknessMap.toJSON(e).uuid),this.attenuationDistance!==void 0&&this.attenuationDistance!==1/0&&(n.attenuationDistance=this.attenuationDistance),this.attenuationColor!==void 0&&(n.attenuationColor=this.attenuationColor.getHex()),this.size!==void 0&&(n.size=this.size),this.shadowSide!==null&&(n.shadowSide=this.shadowSide),this.sizeAttenuation!==void 0&&(n.sizeAttenuation=this.sizeAttenuation),this.blending!==Tn&&(n.blending=this.blending),this.side!==bn&&(n.side=this.side),this.vertexColors===!0&&(n.vertexColors=!0),this.opacity<1&&(n.opacity=this.opacity),this.transparent===!0&&(n.transparent=!0),this.blendSrc!==Qs&&(n.blendSrc=this.blendSrc),this.blendDst!==js&&(n.blendDst=this.blendDst),this.blendEquation!==On&&(n.blendEquation=this.blendEquation),this.blendSrcAlpha!==null&&(n.blendSrcAlpha=this.blendSrcAlpha),this.blendDstAlpha!==null&&(n.blendDstAlpha=this.blendDstAlpha),this.blendEquationAlpha!==null&&(n.blendEquationAlpha=this.blendEquationAlpha),this.blendColor&&this.blendColor.isColor&&(n.blendColor=this.blendColor.getHex()),this.blendAlpha!==0&&(n.blendAlpha=this.blendAlpha),this.depthFunc!==ni&&(n.depthFunc=this.depthFunc),this.depthTest===!1&&(n.depthTest=this.depthTest),this.depthWrite===!1&&(n.depthWrite=this.depthWrite),this.colorWrite===!1&&(n.colorWrite=this.colorWrite),this.stencilWriteMask!==255&&(n.stencilWriteMask=this.stencilWriteMask),this.stencilFunc!==ra&&(n.stencilFunc=this.stencilFunc),this.stencilRef!==0&&(n.stencilRef=this.stencilRef),this.stencilFuncMask!==255&&(n.stencilFuncMask=this.stencilFuncMask),this.stencilFail!==ei&&(n.stencilFail=this.stencilFail),this.stencilZFail!==ei&&(n.stencilZFail=this.stencilZFail),this.stencilZPass!==ei&&(n.stencilZPass=this.stencilZPass),this.stencilWrite===!0&&(n.stencilWrite=this.stencilWrite),this.rotation!==void 0&&this.rotation!==0&&(n.rotation=this.rotation),this.polygonOffset===!0&&(n.polygonOffset=!0),this.polygonOffsetFactor!==0&&(n.polygonOffsetFactor=this.polygonOffsetFactor),this.polygonOffsetUnits!==0&&(n.polygonOffsetUnits=this.polygonOffsetUnits),this.linewidth!==void 0&&this.linewidth!==1&&(n.linewidth=this.linewidth),this.dashSize!==void 0&&(n.dashSize=this.dashSize),this.gapSize!==void 0&&(n.gapSize=this.gapSize),this.scale!==void 0&&(n.scale=this.scale),this.dithering===!0&&(n.dithering=!0),this.alphaTest>0&&(n.alphaTest=this.alphaTest),this.alphaHash===!0&&(n.alphaHash=!0),this.alphaToCoverage===!0&&(n.alphaToCoverage=!0),this.premultipliedAlpha===!0&&(n.premultipliedAlpha=!0),this.forceSinglePass===!0&&(n.forceSinglePass=!0),this.allowOverride===!1&&(n.allowOverride=!1),this.wireframe===!0&&(n.wireframe=!0),this.wireframeLinewidth>1&&(n.wireframeLinewidth=this.wireframeLinewidth),this.wireframeLinecap!=="round"&&(n.wireframeLinecap=this.wireframeLinecap),this.wireframeLinejoin!=="round"&&(n.wireframeLinejoin=this.wireframeLinejoin),this.flatShading===!0&&(n.flatShading=!0),this.visible===!1&&(n.visible=!1),this.toneMapped===!1&&(n.toneMapped=!1),this.fog===!1&&(n.fog=!1),Object.keys(this.userData).length>0&&(n.userData=this.userData);function s(r){let a=[];for(let o in r){let c=r[o];delete c.metadata,a.push(c)}return a}if(t){let r=s(e.textures),a=s(e.images);r.length>0&&(n.textures=r),a.length>0&&(n.images=a)}return n}fromJSON(e,t){if(e.uuid!==void 0&&(this.uuid=e.uuid),e.name!==void 0&&(this.name=e.name),e.color!==void 0&&this.color!==void 0&&this.color.setHex(e.color),e.roughness!==void 0&&(this.roughness=e.roughness),e.metalness!==void 0&&(this.metalness=e.metalness),e.sheen!==void 0&&(this.sheen=e.sheen),e.sheenColor!==void 0&&(this.sheenColor=new Le().setHex(e.sheenColor)),e.sheenRoughness!==void 0&&(this.sheenRoughness=e.sheenRoughness),e.emissive!==void 0&&this.emissive!==void 0&&this.emissive.setHex(e.emissive),e.specular!==void 0&&this.specular!==void 0&&this.specular.setHex(e.specular),e.specularIntensity!==void 0&&(this.specularIntensity=e.specularIntensity),e.specularColor!==void 0&&this.specularColor!==void 0&&this.specularColor.setHex(e.specularColor),e.shininess!==void 0&&(this.shininess=e.shininess),e.clearcoat!==void 0&&(this.clearcoat=e.clearcoat),e.clearcoatRoughness!==void 0&&(this.clearcoatRoughness=e.clearcoatRoughness),e.dispersion!==void 0&&(this.dispersion=e.dispersion),e.iridescence!==void 0&&(this.iridescence=e.iridescence),e.iridescenceIOR!==void 0&&(this.iridescenceIOR=e.iridescenceIOR),e.iridescenceThicknessRange!==void 0&&(this.iridescenceThicknessRange=e.iridescenceThicknessRange),e.transmission!==void 0&&(this.transmission=e.transmission),e.thickness!==void 0&&(this.thickness=e.thickness),e.attenuationDistance!==void 0&&(this.attenuationDistance=e.attenuationDistance),e.attenuationColor!==void 0&&this.attenuationColor!==void 0&&this.attenuationColor.setHex(e.attenuationColor),e.anisotropy!==void 0&&(this.anisotropy=e.anisotropy),e.anisotropyRotation!==void 0&&(this.anisotropyRotation=e.anisotropyRotation),e.fog!==void 0&&(this.fog=e.fog),e.flatShading!==void 0&&(this.flatShading=e.flatShading),e.blending!==void 0&&(this.blending=e.blending),e.combine!==void 0&&(this.combine=e.combine),e.side!==void 0&&(this.side=e.side),e.shadowSide!==void 0&&(this.shadowSide=e.shadowSide),e.opacity!==void 0&&(this.opacity=e.opacity),e.transparent!==void 0&&(this.transparent=e.transparent),e.alphaTest!==void 0&&(this.alphaTest=e.alphaTest),e.alphaHash!==void 0&&(this.alphaHash=e.alphaHash),e.depthFunc!==void 0&&(this.depthFunc=e.depthFunc),e.depthTest!==void 0&&(this.depthTest=e.depthTest),e.depthWrite!==void 0&&(this.depthWrite=e.depthWrite),e.colorWrite!==void 0&&(this.colorWrite=e.colorWrite),e.blendSrc!==void 0&&(this.blendSrc=e.blendSrc),e.blendDst!==void 0&&(this.blendDst=e.blendDst),e.blendEquation!==void 0&&(this.blendEquation=e.blendEquation),e.blendSrcAlpha!==void 0&&(this.blendSrcAlpha=e.blendSrcAlpha),e.blendDstAlpha!==void 0&&(this.blendDstAlpha=e.blendDstAlpha),e.blendEquationAlpha!==void 0&&(this.blendEquationAlpha=e.blendEquationAlpha),e.blendColor!==void 0&&this.blendColor!==void 0&&this.blendColor.setHex(e.blendColor),e.blendAlpha!==void 0&&(this.blendAlpha=e.blendAlpha),e.stencilWriteMask!==void 0&&(this.stencilWriteMask=e.stencilWriteMask),e.stencilFunc!==void 0&&(this.stencilFunc=e.stencilFunc),e.stencilRef!==void 0&&(this.stencilRef=e.stencilRef),e.stencilFuncMask!==void 0&&(this.stencilFuncMask=e.stencilFuncMask),e.stencilFail!==void 0&&(this.stencilFail=e.stencilFail),e.stencilZFail!==void 0&&(this.stencilZFail=e.stencilZFail),e.stencilZPass!==void 0&&(this.stencilZPass=e.stencilZPass),e.stencilWrite!==void 0&&(this.stencilWrite=e.stencilWrite),e.wireframe!==void 0&&(this.wireframe=e.wireframe),e.wireframeLinewidth!==void 0&&(this.wireframeLinewidth=e.wireframeLinewidth),e.wireframeLinecap!==void 0&&(this.wireframeLinecap=e.wireframeLinecap),e.wireframeLinejoin!==void 0&&(this.wireframeLinejoin=e.wireframeLinejoin),e.rotation!==void 0&&(this.rotation=e.rotation),e.linewidth!==void 0&&(this.linewidth=e.linewidth),e.dashSize!==void 0&&(this.dashSize=e.dashSize),e.gapSize!==void 0&&(this.gapSize=e.gapSize),e.scale!==void 0&&(this.scale=e.scale),e.polygonOffset!==void 0&&(this.polygonOffset=e.polygonOffset),e.polygonOffsetFactor!==void 0&&(this.polygonOffsetFactor=e.polygonOffsetFactor),e.polygonOffsetUnits!==void 0&&(this.polygonOffsetUnits=e.polygonOffsetUnits),e.dithering!==void 0&&(this.dithering=e.dithering),e.alphaToCoverage!==void 0&&(this.alphaToCoverage=e.alphaToCoverage),e.premultipliedAlpha!==void 0&&(this.premultipliedAlpha=e.premultipliedAlpha),e.forceSinglePass!==void 0&&(this.forceSinglePass=e.forceSinglePass),e.allowOverride!==void 0&&(this.allowOverride=e.allowOverride),e.visible!==void 0&&(this.visible=e.visible),e.toneMapped!==void 0&&(this.toneMapped=e.toneMapped),e.userData!==void 0&&(this.userData=e.userData),e.vertexColors!==void 0&&(typeof e.vertexColors=="number"?this.vertexColors=e.vertexColors>0:this.vertexColors=e.vertexColors),e.size!==void 0&&(this.size=e.size),e.sizeAttenuation!==void 0&&(this.sizeAttenuation=e.sizeAttenuation),e.map!==void 0&&(this.map=t[e.map]||null),e.matcap!==void 0&&(this.matcap=t[e.matcap]||null),e.alphaMap!==void 0&&(this.alphaMap=t[e.alphaMap]||null),e.bumpMap!==void 0&&(this.bumpMap=t[e.bumpMap]||null),e.bumpScale!==void 0&&(this.bumpScale=e.bumpScale),e.normalMap!==void 0&&(this.normalMap=t[e.normalMap]||null),e.normalMapType!==void 0&&(this.normalMapType=e.normalMapType),e.normalScale!==void 0){let n=e.normalScale;Array.isArray(n)===!1&&(n=[n,n]),this.normalScale=new Re().fromArray(n)}return e.displacementMap!==void 0&&(this.displacementMap=t[e.displacementMap]||null),e.displacementScale!==void 0&&(this.displacementScale=e.displacementScale),e.displacementBias!==void 0&&(this.displacementBias=e.displacementBias),e.roughnessMap!==void 0&&(this.roughnessMap=t[e.roughnessMap]||null),e.metalnessMap!==void 0&&(this.metalnessMap=t[e.metalnessMap]||null),e.emissiveMap!==void 0&&(this.emissiveMap=t[e.emissiveMap]||null),e.emissiveIntensity!==void 0&&(this.emissiveIntensity=e.emissiveIntensity),e.specularMap!==void 0&&(this.specularMap=t[e.specularMap]||null),e.specularIntensityMap!==void 0&&(this.specularIntensityMap=t[e.specularIntensityMap]||null),e.specularColorMap!==void 0&&(this.specularColorMap=t[e.specularColorMap]||null),e.envMap!==void 0&&(this.envMap=t[e.envMap]||null),e.envMapRotation!==void 0&&this.envMapRotation.fromArray(e.envMapRotation),e.envMapIntensity!==void 0&&(this.envMapIntensity=e.envMapIntensity),e.reflectivity!==void 0&&(this.reflectivity=e.reflectivity),e.refractionRatio!==void 0&&(this.refractionRatio=e.refractionRatio),e.lightMap!==void 0&&(this.lightMap=t[e.lightMap]||null),e.lightMapIntensity!==void 0&&(this.lightMapIntensity=e.lightMapIntensity),e.aoMap!==void 0&&(this.aoMap=t[e.aoMap]||null),e.aoMapIntensity!==void 0&&(this.aoMapIntensity=e.aoMapIntensity),e.gradientMap!==void 0&&(this.gradientMap=t[e.gradientMap]||null),e.clearcoatMap!==void 0&&(this.clearcoatMap=t[e.clearcoatMap]||null),e.clearcoatRoughnessMap!==void 0&&(this.clearcoatRoughnessMap=t[e.clearcoatRoughnessMap]||null),e.clearcoatNormalMap!==void 0&&(this.clearcoatNormalMap=t[e.clearcoatNormalMap]||null),e.clearcoatNormalScale!==void 0&&(this.clearcoatNormalScale=new Re().fromArray(e.clearcoatNormalScale)),e.iridescenceMap!==void 0&&(this.iridescenceMap=t[e.iridescenceMap]||null),e.iridescenceThicknessMap!==void 0&&(this.iridescenceThicknessMap=t[e.iridescenceThicknessMap]||null),e.transmissionMap!==void 0&&(this.transmissionMap=t[e.transmissionMap]||null),e.thicknessMap!==void 0&&(this.thicknessMap=t[e.thicknessMap]||null),e.anisotropyMap!==void 0&&(this.anisotropyMap=t[e.anisotropyMap]||null),e.sheenColorMap!==void 0&&(this.sheenColorMap=t[e.sheenColorMap]||null),e.sheenRoughnessMap!==void 0&&(this.sheenRoughnessMap=t[e.sheenRoughnessMap]||null),this}clone(){return new this.constructor().copy(this)}copy(e){this.name=e.name,this.blending=e.blending,this.side=e.side,this.vertexColors=e.vertexColors,this.opacity=e.opacity,this.transparent=e.transparent,this.blendSrc=e.blendSrc,this.blendDst=e.blendDst,this.blendEquation=e.blendEquation,this.blendSrcAlpha=e.blendSrcAlpha,this.blendDstAlpha=e.blendDstAlpha,this.blendEquationAlpha=e.blendEquationAlpha,this.blendColor.copy(e.blendColor),this.blendAlpha=e.blendAlpha,this.depthFunc=e.depthFunc,this.depthTest=e.depthTest,this.depthWrite=e.depthWrite,this.stencilWriteMask=e.stencilWriteMask,this.stencilFunc=e.stencilFunc,this.stencilRef=e.stencilRef,this.stencilFuncMask=e.stencilFuncMask,this.stencilFail=e.stencilFail,this.stencilZFail=e.stencilZFail,this.stencilZPass=e.stencilZPass,this.stencilWrite=e.stencilWrite;let t=e.clippingPlanes,n=null;if(t!==null){let s=t.length;n=new Array(s);for(let r=0;r!==s;++r)n[r]=t[r].clone()}return this.clippingPlanes=n,this.clipIntersection=e.clipIntersection,this.clipShadows=e.clipShadows,this.shadowSide=e.shadowSide,this.colorWrite=e.colorWrite,this.precision=e.precision,this.polygonOffset=e.polygonOffset,this.polygonOffsetFactor=e.polygonOffsetFactor,this.polygonOffsetUnits=e.polygonOffsetUnits,this.dithering=e.dithering,this.alphaTest=e.alphaTest,this.alphaHash=e.alphaHash,this.alphaToCoverage=e.alphaToCoverage,this.premultipliedAlpha=e.premultipliedAlpha,this.forceSinglePass=e.forceSinglePass,this.allowOverride=e.allowOverride,this.visible=e.visible,this.toneMapped=e.toneMapped,this.userData=JSON.parse(JSON.stringify(e.userData)),this}dispose(){this.dispatchEvent({type:"dispose"})}set needsUpdate(e){e===!0&&this.version++}};var Mn=new N,$0=new N,Fs=new N,Un=new N,K0=new N,Os=new N,Q0=new N,es=class{constructor(e=new N,t=new N(0,0,-1)){this.origin=e,this.direction=t}set(e,t){return this.origin.copy(e),this.direction.copy(t),this}copy(e){return this.origin.copy(e.origin),this.direction.copy(e.direction),this}at(e,t){return t.copy(this.origin).addScaledVector(this.direction,e)}lookAt(e){return this.direction.copy(e).sub(this.origin).normalize(),this}recast(e){return this.origin.copy(this.at(e,Mn)),this}closestPointToPoint(e,t){t.subVectors(e,this.origin);let n=t.dot(this.direction);return n<0?t.copy(this.origin):t.copy(this.origin).addScaledVector(this.direction,n)}distanceToPoint(e){return Math.sqrt(this.distanceSqToPoint(e))}distanceSqToPoint(e){let t=Mn.subVectors(e,this.origin).dot(this.direction);return t<0?this.origin.distanceToSquared(e):(Mn.copy(this.origin).addScaledVector(this.direction,t),Mn.distanceToSquared(e))}distanceSqToSegment(e,t,n,s){$0.copy(e).add(t).multiplyScalar(.5),Fs.copy(t).sub(e).normalize(),Un.copy(this.origin).sub($0);let r=e.distanceTo(t)*.5,a=-this.direction.dot(Fs),o=Un.dot(this.direction),c=-Un.dot(Fs),l=Un.lengthSq(),u=Math.abs(1-a*a),f,h,g,_;if(u>0)if(f=a*c-o,h=a*o-c,_=r*u,f>=0)if(h>=-_)if(h<=_){let M=1/u;f*=M,h*=M,g=f*(f+a*h+2*o)+h*(a*f+h+2*c)+l}else h=r,f=Math.max(0,-(a*h+o)),g=-f*f+h*(h+2*c)+l;else h=-r,f=Math.max(0,-(a*h+o)),g=-f*f+h*(h+2*c)+l;else h<=-_?(f=Math.max(0,-(-a*r+o)),h=f>0?-r:Math.min(Math.max(-r,-c),r),g=-f*f+h*(h+2*c)+l):h<=_?(f=0,h=Math.min(Math.max(-r,-c),r),g=h*(h+2*c)+l):(f=Math.max(0,-(a*r+o)),h=f>0?r:Math.min(Math.max(-r,-c),r),g=-f*f+h*(h+2*c)+l);else h=a>0?-r:r,f=Math.max(0,-(a*h+o)),g=-f*f+h*(h+2*c)+l;return n&&n.copy(this.origin).addScaledVector(this.direction,f),s&&s.copy($0).addScaledVector(Fs,h),g}intersectSphere(e,t){Mn.subVectors(e.center,this.origin);let n=Mn.dot(this.direction),s=Mn.dot(Mn)-n*n,r=e.radius*e.radius;if(s>r)return null;let a=Math.sqrt(r-s),o=n-a,c=n+a;return c<0?null:o<0?this.at(c,t):this.at(o,t)}intersectsSphere(e){return e.radius<0?!1:this.distanceSqToPoint(e.center)<=e.radius*e.radius}distanceToPlane(e){let t=e.normal.dot(this.direction);if(t===0)return e.distanceToPoint(this.origin)===0?0:null;let n=-(this.origin.dot(e.normal)+e.constant)/t;return n>=0?n:null}intersectPlane(e,t){let n=this.distanceToPlane(e);return n===null?null:this.at(n,t)}intersectsPlane(e){let t=e.distanceToPoint(this.origin);return t===0||e.normal.dot(this.direction)*t<0}intersectBox(e,t){let n,s,r,a,o,c,l=1/this.direction.x,u=1/this.direction.y,f=1/this.direction.z,h=this.origin;return l>=0?(n=(e.min.x-h.x)*l,s=(e.max.x-h.x)*l):(n=(e.max.x-h.x)*l,s=(e.min.x-h.x)*l),u>=0?(r=(e.min.y-h.y)*u,a=(e.max.y-h.y)*u):(r=(e.max.y-h.y)*u,a=(e.min.y-h.y)*u),n>a||r>s||((r>n||isNaN(n))&&(n=r),(a<s||isNaN(s))&&(s=a),f>=0?(o=(e.min.z-h.z)*f,c=(e.max.z-h.z)*f):(o=(e.max.z-h.z)*f,c=(e.min.z-h.z)*f),n>c||o>s)||((o>n||n!==n)&&(n=o),(c<s||s!==s)&&(s=c),s<0)?null:this.at(n>=0?n:s,t)}intersectsBox(e){return this.intersectBox(e,Mn)!==null}intersectTriangle(e,t,n,s,r){K0.subVectors(t,e),Os.subVectors(n,e),Q0.crossVectors(K0,Os);let a=this.direction.dot(Q0),o;if(a>0){if(s)return null;o=1}else if(a<0)o=-1,a=-a;else return null;Un.subVectors(this.origin,e);let c=o*this.direction.dot(Os.crossVectors(Un,Os));if(c<0)return null;let l=o*this.direction.dot(K0.cross(Un));if(l<0||c+l>a)return null;let u=-o*Un.dot(Q0);return u<0?null:this.at(u/a,r)}applyMatrix4(e){return this.origin.applyMatrix4(e),this.direction.transformDirection(e),this}equals(e){return e.origin.equals(this.origin)&&e.direction.equals(this.direction)}clone(){return new this.constructor().copy(this)}},pn=class extends Vn{constructor(e){super(),this.isMeshBasicMaterial=!0,this.type="MeshBasicMaterial",this.color=new Le(16777215),this.map=null,this.lightMap=null,this.lightMapIntensity=1,this.aoMap=null,this.aoMapIntensity=1,this.specularMap=null,this.alphaMap=null,this.envMap=null,this.envMapRotation=new Bn,this.combine=fa,this.reflectivity=1,this.refractionRatio=.98,this.wireframe=!1,this.wireframeLinewidth=1,this.wireframeLinecap="round",this.wireframeLinejoin="round",this.fog=!0,this.setValues(e)}copy(e){return super.copy(e),this.color.copy(e.color),this.map=e.map,this.lightMap=e.lightMap,this.lightMapIntensity=e.lightMapIntensity,this.aoMap=e.aoMap,this.aoMapIntensity=e.aoMapIntensity,this.specularMap=e.specularMap,this.alphaMap=e.alphaMap,this.envMap=e.envMap,this.envMapRotation.copy(e.envMapRotation),this.combine=e.combine,this.reflectivity=e.reflectivity,this.refractionRatio=e.refractionRatio,this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this.wireframeLinecap=e.wireframeLinecap,this.wireframeLinejoin=e.wireframeLinejoin,this.fog=e.fog,this}},Ao=new at,Qn=new es,Bs=new ii,wo=new N,zs=new N,Vs=new N,ks=new N,j0=new N,Gs=new N,Co=new N,Hs=new N,Et=class extends kt{constructor(e=new Tt,t=new pn){super(),this.isMesh=!0,this.type="Mesh",this.geometry=e,this.material=t,this.morphTargetDictionary=void 0,this.morphTargetInfluences=void 0,this.count=1,this.updateMorphTargets()}copy(e,t){return super.copy(e,t),e.morphTargetInfluences!==void 0&&(this.morphTargetInfluences=e.morphTargetInfluences.slice()),e.morphTargetDictionary!==void 0&&(this.morphTargetDictionary=Object.assign({},e.morphTargetDictionary)),this.material=Array.isArray(e.material)?e.material.slice():e.material,this.geometry=e.geometry,this}updateMorphTargets(){let t=this.geometry.morphAttributes,n=Object.keys(t);if(n.length>0){let s=t[n[0]];if(s!==void 0){this.morphTargetInfluences=[],this.morphTargetDictionary={};for(let r=0,a=s.length;r<a;r++){let o=s[r].name||String(r);this.morphTargetInfluences.push(0),this.morphTargetDictionary[o]=r}}}}getVertexPosition(e,t){let n=this.geometry,s=n.attributes.position,r=n.morphAttributes.position,a=n.morphTargetsRelative;t.fromBufferAttribute(s,e);let o=this.morphTargetInfluences;if(r&&o){Gs.set(0,0,0);for(let c=0,l=r.length;c<l;c++){let u=o[c],f=r[c];u!==0&&(j0.fromBufferAttribute(f,e),a?Gs.addScaledVector(j0,u):Gs.addScaledVector(j0.sub(t),u))}t.add(Gs)}return t}raycast(e,t){let n=this.geometry,s=this.material,r=this.matrixWorld;s!==void 0&&(n.boundingSphere===null&&n.computeBoundingSphere(),Bs.copy(n.boundingSphere),Bs.applyMatrix4(r),Qn.copy(e.ray).recast(e.near),!(Bs.containsPoint(Qn.origin)===!1&&(Qn.intersectSphere(Bs,wo)===null||Qn.origin.distanceToSquared(wo)>(e.far-e.near)**2))&&(Ao.copy(r).invert(),Qn.copy(e.ray).applyMatrix4(Ao),!(n.boundingBox!==null&&Qn.intersectsBox(n.boundingBox)===!1)&&this._computeIntersections(e,t,Qn)))}_computeIntersections(e,t,n){let s,r=this.geometry,a=this.material,o=r.index,c=r.attributes.position,l=r.attributes.uv,u=r.attributes.uv1,f=r.attributes.normal,h=r.groups,g=r.drawRange;if(o!==null)if(Array.isArray(a))for(let _=0,M=h.length;_<M;_++){let m=h[_],d=a[m.materialIndex],A=Math.max(m.start,g.start),C=Math.min(o.count,Math.min(m.start+m.count,g.start+g.count));for(let y=A,E=C;y<E;y+=3){let b=o.getX(y),w=o.getX(y+1),x=o.getX(y+2);s=Ws(this,d,e,n,l,u,f,b,w,x),s&&(s.faceIndex=Math.floor(y/3),s.face.materialIndex=m.materialIndex,t.push(s))}}else{let _=Math.max(0,g.start),M=Math.min(o.count,g.start+g.count);for(let m=_,d=M;m<d;m+=3){let A=o.getX(m),C=o.getX(m+1),y=o.getX(m+2);s=Ws(this,a,e,n,l,u,f,A,C,y),s&&(s.faceIndex=Math.floor(m/3),t.push(s))}}else if(c!==void 0)if(Array.isArray(a))for(let _=0,M=h.length;_<M;_++){let m=h[_],d=a[m.materialIndex],A=Math.max(m.start,g.start),C=Math.min(c.count,Math.min(m.start+m.count,g.start+g.count));for(let y=A,E=C;y<E;y+=3){let b=y,w=y+1,x=y+2;s=Ws(this,d,e,n,l,u,f,b,w,x),s&&(s.faceIndex=Math.floor(y/3),s.face.materialIndex=m.materialIndex,t.push(s))}}else{let _=Math.max(0,g.start),M=Math.min(c.count,g.start+g.count);for(let m=_,d=M;m<d;m+=3){let A=m,C=m+1,y=m+2;s=Ws(this,a,e,n,l,u,f,A,C,y),s&&(s.faceIndex=Math.floor(m/3),t.push(s))}}}};function xc(i,e,t,n,s,r,a,o){let c;if(e.side===Nt?c=n.intersectTriangle(a,r,s,!0,o):c=n.intersectTriangle(s,r,a,e.side===bn,o),c===null)return null;Hs.copy(o),Hs.applyMatrix4(i.matrixWorld);let l=t.ray.origin.distanceTo(Hs);return l<t.near||l>t.far?null:{distance:l,point:Hs.clone(),object:i}}function Ws(i,e,t,n,s,r,a,o,c,l){i.getVertexPosition(o,zs),i.getVertexPosition(c,Vs),i.getVertexPosition(l,ks);let u=xc(i,e,t,n,zs,Vs,ks,Co);if(u){let f=new N;Fn.getBarycoord(Co,zs,Vs,ks,f),s&&(u.uv=Fn.getInterpolatedAttribute(s,o,c,l,f,new Re)),r&&(u.uv1=Fn.getInterpolatedAttribute(r,o,c,l,f,new Re)),a&&(u.normal=Fn.getInterpolatedAttribute(a,o,c,l,f,new N),u.normal.dot(n.direction)>0&&u.normal.multiplyScalar(-1));let h={a:o,b:c,c:l,normal:new N,materialIndex:0};Fn.getNormal(zs,Vs,ks,h.normal),u.face=h,u.barycoord=f}return u}var pr=class extends Ut{constructor(e=null,t=1,n=1,s,r,a,o,c,l=Mt,u=Mt,f,h){super(null,a,o,c,l,u,s,r,f,h),this.isDataTexture=!0,this.image={data:e,width:t,height:n},this.generateMipmaps=!1,this.flipY=!1,this.unpackAlignment=1}};var ea=new N,vc=new N,yc=new Ie,ln=class{constructor(e=new N(1,0,0),t=0){this.isPlane=!0,this.normal=e,this.constant=t}set(e,t){return this.normal.copy(e),this.constant=t,this}setComponents(e,t,n,s){return this.normal.set(e,t,n),this.constant=s,this}setFromNormalAndCoplanarPoint(e,t){return this.normal.copy(e),this.constant=-t.dot(this.normal),this}setFromCoplanarPoints(e,t,n){let s=ea.subVectors(n,t).cross(vc.subVectors(e,t)).normalize();return this.setFromNormalAndCoplanarPoint(s,e),this}copy(e){return this.normal.copy(e.normal),this.constant=e.constant,this}normalize(){let e=1/this.normal.length();return this.normal.multiplyScalar(e),this.constant*=e,this}negate(){return this.constant*=-1,this.normal.negate(),this}distanceToPoint(e){return this.normal.dot(e)+this.constant}distanceToSphere(e){return this.distanceToPoint(e.center)-e.radius}projectPoint(e,t){return t.copy(e).addScaledVector(this.normal,-this.distanceToPoint(e))}intersectLine(e,t,n=!0){let s=e.delta(ea),r=this.normal.dot(s);if(r===0)return this.distanceToPoint(e.start)===0?t.copy(e.start):null;let a=-(e.start.dot(this.normal)+this.constant)/r;return n===!0&&(a<0||a>1)?null:t.copy(e.start).addScaledVector(s,a)}intersectsLine(e){let t=this.distanceToPoint(e.start),n=this.distanceToPoint(e.end);return t<0&&n>0||n<0&&t>0}intersectsBox(e){return e.intersectsPlane(this)}intersectsSphere(e){return e.intersectsPlane(this)}coplanarPoint(e){return e.copy(this.normal).multiplyScalar(-this.constant)}applyMatrix4(e,t){let n=t||yc.getNormalMatrix(e),s=this.coplanarPoint(ea).applyMatrix4(e),r=this.normal.applyMatrix3(n).normalize();return this.constant=-s.dot(r),this}translate(e){return this.constant-=e.dot(this.normal),this}equals(e){return e.normal.equals(this.normal)&&e.constant===this.constant}clone(){return new this.constructor().copy(this)}},jn=new ii,Mc=new Re(.5,.5),Xs=new N,ts=class{constructor(e=new ln,t=new ln,n=new ln,s=new ln,r=new ln,a=new ln){this.planes=[e,t,n,s,r,a]}set(e,t,n,s,r,a){let o=this.planes;return o[0].copy(e),o[1].copy(t),o[2].copy(n),o[3].copy(s),o[4].copy(r),o[5].copy(a),this}copy(e){let t=this.planes;for(let n=0;n<6;n++)t[n].copy(e.planes[n]);return this}setFromProjectionMatrix(e,t=Qt,n=!1){let s=this.planes,r=e.elements,a=r[0],o=r[1],c=r[2],l=r[3],u=r[4],f=r[5],h=r[6],g=r[7],_=r[8],M=r[9],m=r[10],d=r[11],A=r[12],C=r[13],y=r[14],E=r[15];if(s[0].setComponents(l-a,g-u,d-_,E-A).normalize(),s[1].setComponents(l+a,g+u,d+_,E+A).normalize(),s[2].setComponents(l+o,g+f,d+M,E+C).normalize(),s[3].setComponents(l-o,g-f,d-M,E-C).normalize(),n)s[4].setComponents(c,h,m,y).normalize(),s[5].setComponents(l-c,g-h,d-m,E-y).normalize();else if(s[4].setComponents(l-c,g-h,d-m,E-y).normalize(),t===Qt)s[5].setComponents(l+c,g+h,d+m,E+y).normalize();else if(t===Yi)s[5].setComponents(c,h,m,y).normalize();else throw new Error("THREE.Frustum.setFromProjectionMatrix(): Invalid coordinate system: "+t);return this}intersectsObject(e){if(e.boundingSphere!==void 0)e.boundingSphere===null&&e.computeBoundingSphere(),jn.copy(e.boundingSphere).applyMatrix4(e.matrixWorld);else{let t=e.geometry;t.boundingSphere===null&&t.computeBoundingSphere(),jn.copy(t.boundingSphere).applyMatrix4(e.matrixWorld)}return this.intersectsSphere(jn)}intersectsSprite(e){jn.center.set(0,0,0);let t=Mc.distanceTo(e.center);return jn.radius=.7071067811865476+t,jn.applyMatrix4(e.matrixWorld),this.intersectsSphere(jn)}intersectsSphere(e){let t=this.planes,n=e.center,s=-e.radius;for(let r=0;r<6;r++)if(t[r].distanceToPoint(n)<s)return!1;return!0}intersectsBox(e){let t=this.planes;for(let n=0;n<6;n++){let s=t[n];if(Xs.x=s.normal.x>0?e.max.x:e.min.x,Xs.y=s.normal.y>0?e.max.y:e.min.y,Xs.z=s.normal.z>0?e.max.z:e.min.z,s.distanceToPoint(Xs)<0)return!1}return!0}containsPoint(e){let t=this.planes;for(let n=0;n<6;n++)if(t[n].distanceToPoint(e)<0)return!1;return!0}clone(){return new this.constructor().copy(this)}};var Ci=class extends Vn{constructor(e){super(),this.isPointsMaterial=!0,this.type="PointsMaterial",this.color=new Le(16777215),this.map=null,this.alphaMap=null,this.size=1,this.sizeAttenuation=!0,this.fog=!0,this.setValues(e)}copy(e){return super.copy(e),this.color.copy(e.color),this.map=e.map,this.alphaMap=e.alphaMap,this.size=e.size,this.sizeAttenuation=e.sizeAttenuation,this.fog=e.fog,this}},Ro=new at,oa=new es,qs=new ii,Ys=new N,ns=class extends kt{constructor(e=new Tt,t=new Ci){super(),this.isPoints=!0,this.type="Points",this.geometry=e,this.material=t,this.morphTargetDictionary=void 0,this.morphTargetInfluences=void 0,this.updateMorphTargets()}copy(e,t){return super.copy(e,t),this.material=Array.isArray(e.material)?e.material.slice():e.material,this.geometry=e.geometry,this}raycast(e,t){let n=this.geometry,s=this.matrixWorld,r=e.params.Points.threshold,a=n.drawRange;if(n.boundingSphere===null&&n.computeBoundingSphere(),qs.copy(n.boundingSphere),qs.applyMatrix4(s),qs.radius+=r,e.ray.intersectsSphere(qs)===!1)return;Ro.copy(s).invert(),oa.copy(e.ray).applyMatrix4(Ro);let o=r/((this.scale.x+this.scale.y+this.scale.z)/3),c=o*o,l=n.index,f=n.attributes.position;if(l!==null){let h=Math.max(0,a.start),g=Math.min(l.count,a.start+a.count);for(let _=h,M=g;_<M;_++){let m=l.getX(_);Ys.fromBufferAttribute(f,m),Po(Ys,m,c,s,e,t,this)}}else{let h=Math.max(0,a.start),g=Math.min(f.count,a.start+a.count);for(let _=h,M=g;_<M;_++)Ys.fromBufferAttribute(f,_),Po(Ys,_,c,s,e,t,this)}}updateMorphTargets(){let t=this.geometry.morphAttributes,n=Object.keys(t);if(n.length>0){let s=t[n[0]];if(s!==void 0){this.morphTargetInfluences=[],this.morphTargetDictionary={};for(let r=0,a=s.length;r<a;r++){let o=s[r].name||String(r);this.morphTargetInfluences.push(0),this.morphTargetDictionary[o]=r}}}}};function Po(i,e,t,n,s,r,a){let o=oa.distanceSqToPoint(i);if(o<t){let c=new N;oa.closestPointToPoint(i,c),c.applyMatrix4(n);let l=s.ray.origin.distanceTo(c);if(l<s.near||l>s.far)return;r.push({distance:l,distanceToRay:Math.sqrt(o),point:c,index:e,face:null,faceIndex:null,barycoord:null,object:a})}}var is=class extends Ut{constructor(e=[],t=Wn,n,s,r,a,o,c,l,u){super(e,t,n,s,r,a,o,c,l,u),this.isCubeTexture=!0,this.flipY=!1}get images(){return this.image}set images(e){this.image=e}},ss=class extends Ut{constructor(e,t,n,s,r,a,o,c,l){super(e,t,n,s,r,a,o,c,l),this.isCanvasTexture=!0,this.needsUpdate=!0}};var En=class extends Ut{constructor(e,t,n=en,s,r,a,o=Mt,c=Mt,l,u=un,f=1){if(u!==un&&u!==qn)throw new Error("THREE.DepthTexture: format must be either THREE.DepthFormat or THREE.DepthStencilFormat");let h={width:e,height:t,depth:f};super(h,s,r,a,o,c,u,n,l),this.isDepthTexture=!0,this.flipY=!1,this.generateMipmaps=!1,this.compareFunction=null}copy(e){return super.copy(e),this.source=new Ai(Object.assign({},e.image)),this.compareFunction=e.compareFunction,this}toJSON(e){let t=super.toJSON(e);return this.compareFunction!==null&&(t.compareFunction=this.compareFunction),t}},mr=class extends En{constructor(e,t=en,n=Wn,s,r,a=Mt,o=Mt,c,l=un){let u={width:e,height:e,depth:1},f=[u,u,u,u,u,u];super(e,e,t,n,s,r,a,o,c,l),this.image=f,this.isCubeDepthTexture=!0,this.isCubeTexture=!0}get images(){return this.image}set images(e){this.image=e}},rs=class extends Ut{constructor(e=null){super(),this.sourceTexture=e,this.isExternalTexture=!0}copy(e){return super.copy(e),this.sourceTexture=e.sourceTexture,this}},Ri=class i extends Tt{constructor(e=1,t=1,n=1,s=1,r=1,a=1){super(),this.type="BoxGeometry",this.parameters={width:e,height:t,depth:n,widthSegments:s,heightSegments:r,depthSegments:a};let o=this;s=Math.floor(s),r=Math.floor(r),a=Math.floor(a);let c=[],l=[],u=[],f=[],h=0,g=0;_("z","y","x",-1,-1,n,t,e,a,r,0),_("z","y","x",1,-1,n,t,-e,a,r,1),_("x","z","y",1,1,e,n,t,s,a,2),_("x","z","y",1,-1,e,n,-t,s,a,3),_("x","y","z",1,-1,e,t,n,s,r,4),_("x","y","z",-1,-1,e,t,-n,s,r,5),this.setIndex(c),this.setAttribute("position",new ht(l,3)),this.setAttribute("normal",new ht(u,3)),this.setAttribute("uv",new ht(f,2));function _(M,m,d,A,C,y,E,b,w,x,T){let I=y/w,R=E/x,F=y/2,Y=E/2,Z=b/2,z=w+1,X=x+1,H=0,O=0,Q=new N;for(let te=0;te<X;te++){let de=te*R-Y;for(let me=0;me<z;me++){let He=me*I-F;Q[M]=He*A,Q[m]=de*C,Q[d]=Z,l.push(Q.x,Q.y,Q.z),Q[M]=0,Q[m]=0,Q[d]=b>0?1:-1,u.push(Q.x,Q.y,Q.z),f.push(me/w),f.push(1-te/x),H+=1}}for(let te=0;te<x;te++)for(let de=0;de<w;de++){let me=h+de+z*te,He=h+de+z*(te+1),nt=h+(de+1)+z*(te+1),We=h+(de+1)+z*te;c.push(me,He,We),c.push(He,nt,We),O+=6}o.addGroup(g,O,T),g+=O,h+=H}}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new i(e.width,e.height,e.depth,e.widthSegments,e.heightSegments,e.depthSegments)}};var as=class i extends Tt{constructor(e=1,t=1,n=1,s=1){super(),this.type="PlaneGeometry",this.parameters={width:e,height:t,widthSegments:n,heightSegments:s};let r=e/2,a=t/2,o=Math.floor(n),c=Math.floor(s),l=o+1,u=c+1,f=e/o,h=t/c,g=[],_=[],M=[],m=[];for(let d=0;d<u;d++){let A=d*h-a;for(let C=0;C<l;C++){let y=C*f-r;_.push(y,-A,0),M.push(0,0,1),m.push(C/o),m.push(1-d/c)}}for(let d=0;d<c;d++)for(let A=0;A<o;A++){let C=A+l*d,y=A+l*(d+1),E=A+1+l*(d+1),b=A+1+l*d;g.push(C,y,b),g.push(y,E,b)}this.setIndex(g),this.setAttribute("position",new ht(_,3)),this.setAttribute("normal",new ht(M,3)),this.setAttribute("uv",new ht(m,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new i(e.width,e.height,e.widthSegments,e.heightSegments)}},os=class i extends Tt{constructor(e=.5,t=1,n=32,s=1,r=0,a=Math.PI*2){super(),this.type="RingGeometry",this.parameters={innerRadius:e,outerRadius:t,thetaSegments:n,phiSegments:s,thetaStart:r,thetaLength:a},n=Math.max(3,n),s=Math.max(1,s);let o=[],c=[],l=[],u=[],f=e,h=(t-e)/s,g=new N,_=new Re;for(let M=0;M<=s;M++){for(let m=0;m<=n;m++){let d=r+m/n*a;g.x=f*Math.cos(d),g.y=f*Math.sin(d),c.push(g.x,g.y,g.z),l.push(0,0,1),_.x=(g.x/t+1)/2,_.y=(g.y/t+1)/2,u.push(_.x,_.y)}f+=h}for(let M=0;M<s;M++){let m=M*(n+1);for(let d=0;d<n;d++){let A=d+m,C=A,y=A+n+1,E=A+n+2,b=A+1;o.push(C,y,b),o.push(y,E,b)}}this.setIndex(o),this.setAttribute("position",new ht(c,3)),this.setAttribute("normal",new ht(l,3)),this.setAttribute("uv",new ht(u,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new i(e.innerRadius,e.outerRadius,e.thetaSegments,e.phiSegments,e.thetaStart,e.thetaLength)}};var ls=class i extends Tt{constructor(e=1,t=32,n=16,s=0,r=Math.PI*2,a=0,o=Math.PI){super(),this.type="SphereGeometry",this.parameters={radius:e,widthSegments:t,heightSegments:n,phiStart:s,phiLength:r,thetaStart:a,thetaLength:o},t=Math.max(3,Math.floor(t)),n=Math.max(2,Math.floor(n));let c=Math.min(a+o,Math.PI),l=0,u=[],f=new N,h=new N,g=[],_=[],M=[],m=[];for(let d=0;d<=n;d++){let A=[],C=d/n,y=a+C*o,E=e*Math.cos(y),b=Math.sqrt(e*e-E*E),w=0;d===0&&a===0?w=.5/t:d===n&&c===Math.PI&&(w=-.5/t);for(let x=0;x<=t;x++){let T=x/t,I=s+T*r;f.x=-b*Math.cos(I),f.y=E,f.z=b*Math.sin(I),_.push(f.x,f.y,f.z),h.copy(f).normalize(),M.push(h.x,h.y,h.z),m.push(T+w,1-C),A.push(l++)}u.push(A)}for(let d=0;d<n;d++)for(let A=0;A<t;A++){let C=u[d][A+1],y=u[d][A],E=u[d+1][A],b=u[d+1][A+1];(d!==0||a>0)&&g.push(C,y,b),(d!==n-1||c<Math.PI)&&g.push(y,E,b)}this.setIndex(g),this.setAttribute("position",new ht(_,3)),this.setAttribute("normal",new ht(M,3)),this.setAttribute("uv",new ht(m,2))}copy(e){return super.copy(e),this.parameters=Object.assign({},e.parameters),this}static fromJSON(e){return new i(e.radius,e.widthSegments,e.heightSegments,e.phiStart,e.phiLength,e.thetaStart,e.thetaLength)}};function ai(i){let e={};for(let t in i){e[t]={};for(let n in i[t]){let s=i[t][n];if(Io(s))s.isRenderTargetTexture?(we("UniformsUtils: Textures of render targets cannot be cloned via cloneUniforms() or mergeUniforms()."),e[t][n]=null):e[t][n]=s.clone();else if(Array.isArray(s))if(Io(s[0])){let r=[];for(let a=0,o=s.length;a<o;a++)r[a]=s[a].clone();e[t][n]=r}else e[t][n]=s.slice();else e[t][n]=s}}return e}function Lt(i){let e={};for(let t=0;t<i.length;t++){let n=ai(i[t]);for(let s in n)e[s]=n[s]}return e}function Io(i){return i&&(i.isColor||i.isMatrix3||i.isMatrix4||i.isVector2||i.isVector3||i.isVector4||i.isTexture||i.isQuaternion)}function Sc(i){let e=[];for(let t=0;t<i.length;t++)e.push(i[t].clone());return e}function La(i){let e=i.getRenderTarget();return e===null?i.outputColorSpace:e.isXRRenderTarget===!0?e.texture.colorSpace:ze.workingColorSpace}var oi={clone:ai,merge:Lt},bc=`void main() {
	gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );
}`,Tc=`void main() {
	gl_FragColor = vec4( 1.0, 0.0, 0.0, 1.0 );
}`,ut=class extends Vn{constructor(e){super(),this.isShaderMaterial=!0,this.type="ShaderMaterial",this.defines={},this.uniforms={},this.uniformsGroups=[],this.vertexShader=bc,this.fragmentShader=Tc,this.linewidth=1,this.wireframe=!1,this.wireframeLinewidth=1,this.fog=!1,this.lights=!1,this.clipping=!1,this.forceSinglePass=!0,this.extensions={clipCullDistance:!1,multiDraw:!1},this.defaultAttributeValues={color:[1,1,1],uv:[0,0],uv1:[0,0]},this.index0AttributeName=void 0,this.uniformsNeedUpdate=!1,this.glslVersion=null,e!==void 0&&this.setValues(e)}copy(e){return super.copy(e),this.fragmentShader=e.fragmentShader,this.vertexShader=e.vertexShader,this.uniforms=ai(e.uniforms),this.uniformsGroups=Sc(e.uniformsGroups),this.defines=Object.assign({},e.defines),this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this.fog=e.fog,this.lights=e.lights,this.clipping=e.clipping,this.extensions=Object.assign({},e.extensions),this.glslVersion=e.glslVersion,this.defaultAttributeValues=Object.assign({},e.defaultAttributeValues),this.index0AttributeName=e.index0AttributeName,this.uniformsNeedUpdate=e.uniformsNeedUpdate,this}toJSON(e){let t=super.toJSON(e);t.glslVersion=this.glslVersion,t.uniforms={};for(let s in this.uniforms){let a=this.uniforms[s].value;a&&a.isTexture?t.uniforms[s]={type:"t",value:a.toJSON(e).uuid}:a&&a.isColor?t.uniforms[s]={type:"c",value:a.getHex()}:a&&a.isVector2?t.uniforms[s]={type:"v2",value:a.toArray()}:a&&a.isVector3?t.uniforms[s]={type:"v3",value:a.toArray()}:a&&a.isVector4?t.uniforms[s]={type:"v4",value:a.toArray()}:a&&a.isMatrix3?t.uniforms[s]={type:"m3",value:a.toArray()}:a&&a.isMatrix4?t.uniforms[s]={type:"m4",value:a.toArray()}:t.uniforms[s]={value:a}}Object.keys(this.defines).length>0&&(t.defines=this.defines),t.vertexShader=this.vertexShader,t.fragmentShader=this.fragmentShader,t.lights=this.lights,t.clipping=this.clipping;let n={};for(let s in this.extensions)this.extensions[s]===!0&&(n[s]=!0);return Object.keys(n).length>0&&(t.extensions=n),t}fromJSON(e,t){if(super.fromJSON(e,t),e.uniforms!==void 0)for(let n in e.uniforms){let s=e.uniforms[n];switch(this.uniforms[n]={},s.type){case"t":this.uniforms[n].value=t[s.value]||null;break;case"c":this.uniforms[n].value=new Le().setHex(s.value);break;case"v2":this.uniforms[n].value=new Re().fromArray(s.value);break;case"v3":this.uniforms[n].value=new N().fromArray(s.value);break;case"v4":this.uniforms[n].value=new tt().fromArray(s.value);break;case"m3":this.uniforms[n].value=new Ie().fromArray(s.value);break;case"m4":this.uniforms[n].value=new at().fromArray(s.value);break;default:this.uniforms[n].value=s.value}}if(e.defines!==void 0&&(this.defines=e.defines),e.vertexShader!==void 0&&(this.vertexShader=e.vertexShader),e.fragmentShader!==void 0&&(this.fragmentShader=e.fragmentShader),e.glslVersion!==void 0&&(this.glslVersion=e.glslVersion),e.extensions!==void 0)for(let n in e.extensions)this.extensions[n]=e.extensions[n];return e.lights!==void 0&&(this.lights=e.lights),e.clipping!==void 0&&(this.clipping=e.clipping),this}},gr=class extends ut{constructor(e){super(e),this.isRawShaderMaterial=!0,this.type="RawShaderMaterial"}};var _r=class extends Vn{constructor(e){super(),this.isMeshDepthMaterial=!0,this.type="MeshDepthMaterial",this.depthPacking=sl,this.map=null,this.alphaMap=null,this.displacementMap=null,this.displacementScale=1,this.displacementBias=0,this.wireframe=!1,this.wireframeLinewidth=1,this.setValues(e)}copy(e){return super.copy(e),this.depthPacking=e.depthPacking,this.map=e.map,this.alphaMap=e.alphaMap,this.displacementMap=e.displacementMap,this.displacementScale=e.displacementScale,this.displacementBias=e.displacementBias,this.wireframe=e.wireframe,this.wireframeLinewidth=e.wireframeLinewidth,this}},xr=class extends Vn{constructor(e){super(),this.isMeshDistanceMaterial=!0,this.type="MeshDistanceMaterial",this.map=null,this.alphaMap=null,this.displacementMap=null,this.displacementScale=1,this.displacementBias=0,this.setValues(e)}copy(e){return super.copy(e),this.map=e.map,this.alphaMap=e.alphaMap,this.displacementMap=e.displacementMap,this.displacementScale=e.displacementScale,this.displacementBias=e.displacementBias,this}};function Zs(i,e){return!i||i.constructor===e?i:typeof e.BYTES_PER_ELEMENT=="number"?new e(i):Array.prototype.slice.call(i)}var kn=class{constructor(e,t,n,s){this.parameterPositions=e,this._cachedIndex=0,this.resultBuffer=s!==void 0?s:new t.constructor(n),this.sampleValues=t,this.valueSize=n,this.settings=null,this.DefaultSettings_={}}evaluate(e){let t=this.parameterPositions,n=this._cachedIndex,s=t[n],r=t[n-1];n:{e:{let a;t:{i:if(!(e<s)){for(let o=n+2;;){if(s===void 0){if(e<r)break i;return n=t.length,this._cachedIndex=n,this.copySampleValue_(n-1)}if(n===o)break;if(r=s,s=t[++n],e<s)break e}a=t.length;break t}if(!(e>=r)){let o=t[1];e<o&&(n=2,r=o);for(let c=n-2;;){if(r===void 0)return this._cachedIndex=0,this.copySampleValue_(0);if(n===c)break;if(s=r,r=t[--n-1],e>=r)break e}a=n,n=0;break t}break n}for(;n<a;){let o=n+a>>>1;e<t[o]?a=o:n=o+1}if(s=t[n],r=t[n-1],r===void 0)return this._cachedIndex=0,this.copySampleValue_(0);if(s===void 0)return n=t.length,this._cachedIndex=n,this.copySampleValue_(n-1)}this._cachedIndex=n,this.intervalChanged_(n,r,s)}return this.interpolate_(n,r,e,s)}getSettings_(){return this.settings||this.DefaultSettings_}copySampleValue_(e){let t=this.resultBuffer,n=this.sampleValues,s=this.valueSize,r=e*s;for(let a=0;a!==s;++a)t[a]=n[r+a];return t}interpolate_(){throw new Error("THREE.Interpolant: Call to abstract method.")}intervalChanged_(){}},vr=class extends kn{constructor(e,t,n,s){super(e,t,n,s),this._weightPrev=-0,this._offsetPrev=-0,this._weightNext=-0,this._offsetNext=-0,this.DefaultSettings_={endingStart:na,endingEnd:na}}intervalChanged_(e,t,n){let s=this.parameterPositions,r=e-2,a=e+1,o=s[r],c=s[a];if(o===void 0)switch(this.getSettings_().endingStart){case ia:r=e,o=2*t-n;break;case sa:r=s.length-2,o=t+s[r]-s[r+1];break;default:r=e,o=n}if(c===void 0)switch(this.getSettings_().endingEnd){case ia:a=e,c=2*n-t;break;case sa:a=1,c=n+s[1]-s[0];break;default:a=e-1,c=t}let l=(n-t)*.5,u=this.valueSize;this._weightPrev=l/(t-o),this._weightNext=l/(c-n),this._offsetPrev=r*u,this._offsetNext=a*u}interpolate_(e,t,n,s){let r=this.resultBuffer,a=this.sampleValues,o=this.valueSize,c=e*o,l=c-o,u=this._offsetPrev,f=this._offsetNext,h=this._weightPrev,g=this._weightNext,_=(n-t)/(s-t),M=_*_,m=M*_,d=-h*m+2*h*M-h*_,A=(1+h)*m+(-1.5-2*h)*M+(-.5+h)*_+1,C=(-1-g)*m+(1.5+g)*M+.5*_,y=g*m-g*M;for(let E=0;E!==o;++E)r[E]=d*a[u+E]+A*a[l+E]+C*a[c+E]+y*a[f+E];return r}},yr=class extends kn{constructor(e,t,n,s){super(e,t,n,s)}interpolate_(e,t,n,s){let r=this.resultBuffer,a=this.sampleValues,o=this.valueSize,c=e*o,l=c-o,u=(n-t)/(s-t),f=1-u;for(let h=0;h!==o;++h)r[h]=a[l+h]*f+a[c+h]*u;return r}},Mr=class extends kn{constructor(e,t,n,s){super(e,t,n,s)}interpolate_(e){return this.copySampleValue_(e-1)}},Sr=class extends kn{interpolate_(e,t,n,s){let r=this.resultBuffer,a=this.sampleValues,o=this.valueSize,c=e*o,l=c-o,u=this.inTangents,f=this.outTangents;if(!u||!f){let _=(n-t)/(s-t),M=1-_;for(let m=0;m!==o;++m)r[m]=a[l+m]*M+a[c+m]*_;return r}let h=o*2,g=e-1;for(let _=0;_!==o;++_){let M=a[l+_],m=a[c+_],d=g*h+_*2,A=f[d],C=f[d+1],y=e*h+_*2,E=u[y],b=u[y+1],w=(n-t)/(s-t),x,T,I,R,F;for(let Y=0;Y<8;Y++){x=w*w,T=x*w,I=1-w,R=I*I,F=R*I;let z=F*t+3*R*w*A+3*I*x*E+T*s-n;if(Math.abs(z)<1e-10)break;let X=3*R*(A-t)+6*I*w*(E-A)+3*x*(s-E);if(Math.abs(X)<1e-10)break;w=w-z/X,w=Math.max(0,Math.min(1,w))}r[_]=F*M+3*R*w*C+3*I*x*b+T*m}return r}},Gt=class{constructor(e,t,n,s){if(e===void 0)throw new Error("THREE.KeyframeTrack: track name is undefined");if(t===void 0||t.length===0)throw new Error("THREE.KeyframeTrack: no keyframes in track named "+e);this.name=e,this.times=Zs(t,this.TimeBufferType),this.values=Zs(n,this.ValueBufferType),this.setInterpolation(s||this.DefaultInterpolation)}static toJSON(e){let t=e.constructor,n;if(t.toJSON!==this.toJSON)n=t.toJSON(e);else{n={name:e.name,times:Zs(e.times,Array),values:Zs(e.values,Array)};let s=e.getInterpolation();s!==e.DefaultInterpolation&&(n.interpolation=s)}return n.type=e.ValueTypeName,n}InterpolantFactoryMethodDiscrete(e){return new Mr(this.times,this.values,this.getValueSize(),e)}InterpolantFactoryMethodLinear(e){return new yr(this.times,this.values,this.getValueSize(),e)}InterpolantFactoryMethodSmooth(e){return new vr(this.times,this.values,this.getValueSize(),e)}InterpolantFactoryMethodBezier(e){let t=new Sr(this.times,this.values,this.getValueSize(),e);return this.settings&&(t.inTangents=this.settings.inTangents,t.outTangents=this.settings.outTangents),t}setInterpolation(e){let t;switch(e){case Wi:t=this.InterpolantFactoryMethodDiscrete;break;case cr:t=this.InterpolantFactoryMethodLinear;break;case Ks:t=this.InterpolantFactoryMethodSmooth;break;case ta:t=this.InterpolantFactoryMethodBezier;break}if(t===void 0){let n="unsupported interpolation for "+this.ValueTypeName+" keyframe track named "+this.name;if(this.createInterpolant===void 0)if(e!==this.DefaultInterpolation)this.setInterpolation(this.DefaultInterpolation);else throw new Error(n);return we("KeyframeTrack:",n),this}return this.createInterpolant=t,this}getInterpolation(){switch(this.createInterpolant){case this.InterpolantFactoryMethodDiscrete:return Wi;case this.InterpolantFactoryMethodLinear:return cr;case this.InterpolantFactoryMethodSmooth:return Ks;case this.InterpolantFactoryMethodBezier:return ta}}getValueSize(){return this.values.length/this.times.length}shift(e){if(e!==0){let t=this.times;for(let n=0,s=t.length;n!==s;++n)t[n]+=e}return this}scale(e){if(e!==1){let t=this.times;for(let n=0,s=t.length;n!==s;++n)t[n]*=e}return this}trim(e,t){let n=this.times,s=n.length,r=0,a=s-1;for(;r!==s&&n[r]<e;)++r;for(;a!==-1&&n[a]>t;)--a;if(++a,r!==0||a!==s){r>=a&&(a=Math.max(a,1),r=a-1);let o=this.getValueSize();this.times=n.slice(r,a),this.values=this.values.slice(r*o,a*o)}return this}validate(){let e=!0,t=this.getValueSize();t-Math.floor(t)!==0&&(Ce("KeyframeTrack: Invalid value size in track.",this),e=!1);let n=this.times,s=this.values,r=n.length;r===0&&(Ce("KeyframeTrack: Track is empty.",this),e=!1);let a=null;for(let o=0;o!==r;o++){let c=n[o];if(typeof c=="number"&&isNaN(c)){Ce("KeyframeTrack: Time is not a valid number.",this,o,c),e=!1;break}if(a!==null&&a>c){Ce("KeyframeTrack: Out of order keys.",this,o,c,a),e=!1;break}a=c}if(s!==void 0&&nc(s))for(let o=0,c=s.length;o!==c;++o){let l=s[o];if(isNaN(l)){Ce("KeyframeTrack: Value is not a valid number.",this,o,l),e=!1;break}}return e}optimize(){let e=this.times.slice(),t=this.values.slice(),n=this.getValueSize(),s=this.getInterpolation()===Ks,r=e.length-1,a=1;for(let o=1;o<r;++o){let c=!1,l=e[o],u=e[o+1];if(l!==u&&(o!==1||l!==e[0]))if(s)c=!0;else{let f=o*n,h=f-n,g=f+n;for(let _=0;_!==n;++_){let M=t[f+_];if(M!==t[h+_]||M!==t[g+_]){c=!0;break}}}if(c){if(o!==a){e[a]=e[o];let f=o*n,h=a*n;for(let g=0;g!==n;++g)t[h+g]=t[f+g]}++a}}if(r>0){e[a]=e[r];for(let o=r*n,c=a*n,l=0;l!==n;++l)t[c+l]=t[o+l];++a}return a!==e.length?(this.times=e.slice(0,a),this.values=t.slice(0,a*n)):(this.times=e,this.values=t),this}clone(){let e=this.times.slice(),t=this.values.slice(),n=this.constructor,s=new n(this.name,e,t);return s.createInterpolant=this.createInterpolant,s}};Gt.prototype.ValueTypeName="";Gt.prototype.TimeBufferType=Float32Array;Gt.prototype.ValueBufferType=Float32Array;Gt.prototype.DefaultInterpolation=cr;var Gn=class extends Gt{constructor(e,t,n){super(e,t,n)}};Gn.prototype.ValueTypeName="bool";Gn.prototype.ValueBufferType=Array;Gn.prototype.DefaultInterpolation=Wi;Gn.prototype.InterpolantFactoryMethodLinear=void 0;Gn.prototype.InterpolantFactoryMethodSmooth=void 0;var br=class extends Gt{constructor(e,t,n,s){super(e,t,n,s)}};br.prototype.ValueTypeName="color";var Tr=class extends Gt{constructor(e,t,n,s){super(e,t,n,s)}};Tr.prototype.ValueTypeName="number";var Er=class extends kn{constructor(e,t,n,s){super(e,t,n,s)}interpolate_(e,t,n,s){let r=this.resultBuffer,a=this.sampleValues,o=this.valueSize,c=(n-t)/(s-t),l=e*o;for(let u=l+o;l!==u;l+=4)fn.slerpFlat(r,0,a,l-o,a,l,c);return r}},cs=class extends Gt{constructor(e,t,n,s){super(e,t,n,s)}InterpolantFactoryMethodLinear(e){return new Er(this.times,this.values,this.getValueSize(),e)}};cs.prototype.ValueTypeName="quaternion";cs.prototype.InterpolantFactoryMethodSmooth=void 0;var Hn=class extends Gt{constructor(e,t,n){super(e,t,n)}};Hn.prototype.ValueTypeName="string";Hn.prototype.ValueBufferType=Array;Hn.prototype.DefaultInterpolation=Wi;Hn.prototype.InterpolantFactoryMethodLinear=void 0;Hn.prototype.InterpolantFactoryMethodSmooth=void 0;var Ar=class extends Gt{constructor(e,t,n,s){super(e,t,n,s)}};Ar.prototype.ValueTypeName="vector";var wr=class{constructor(e,t,n){let s=this,r=!1,a=0,o=0,c,l=[];this.onStart=void 0,this.onLoad=e,this.onProgress=t,this.onError=n,this._abortController=null,this.itemStart=function(u){o++,r===!1&&s.onStart!==void 0&&s.onStart(u,a,o),r=!0},this.itemEnd=function(u){a++,s.onProgress!==void 0&&s.onProgress(u,a,o),a===o&&(r=!1,s.onLoad!==void 0&&s.onLoad())},this.itemError=function(u){s.onError!==void 0&&s.onError(u)},this.resolveURL=function(u){return u=u.normalize("NFC"),c?c(u):u},this.setURLModifier=function(u){return c=u,this},this.addHandler=function(u,f){return l.push(u,f),this},this.removeHandler=function(u){let f=l.indexOf(u);return f!==-1&&l.splice(f,2),this},this.getHandler=function(u){for(let f=0,h=l.length;f<h;f+=2){let g=l[f],_=l[f+1];if(g.global&&(g.lastIndex=0),g.test(u))return _}return null},this.abort=function(){return this.abortController.abort(),this._abortController=null,this}}get abortController(){return this._abortController||(this._abortController=new AbortController),this._abortController}},_l=new wr,Cr=class{constructor(e){this.manager=e!==void 0?e:_l,this.crossOrigin="anonymous",this.withCredentials=!1,this.path="",this.resourcePath="",this.requestHeader={},typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("observe",{detail:this}))}load(){}loadAsync(e,t){let n=this;return new Promise(function(s,r){n.load(e,s,t,r)})}parse(){}setCrossOrigin(e){return this.crossOrigin=e,this}setWithCredentials(e){return this.withCredentials=e,this}setPath(e){return this.path=e,this}setResourcePath(e){return this.resourcePath=e,this}setRequestHeader(e){return this.requestHeader=e,this}abort(){return this}};Cr.DEFAULT_MATERIAL_NAME="__DEFAULT";var Js=new N,$s=new fn,on=new N,hs=class extends kt{constructor(){super(),this.isCamera=!0,this.type="Camera",this.matrixWorldInverse=new at,this.projectionMatrix=new at,this.projectionMatrixInverse=new at,this.coordinateSystem=Qt,this._reversedDepth=!1}get reversedDepth(){return this._reversedDepth}copy(e,t){return super.copy(e,t),this.matrixWorldInverse.copy(e.matrixWorldInverse),this.projectionMatrix.copy(e.projectionMatrix),this.projectionMatrixInverse.copy(e.projectionMatrixInverse),this.coordinateSystem=e.coordinateSystem,this}getWorldDirection(e){return super.getWorldDirection(e).negate()}updateMatrixWorld(e){super.updateMatrixWorld(e),this.matrixWorld.decompose(Js,$s,on),on.x===1&&on.y===1&&on.z===1?this.matrixWorldInverse.copy(this.matrixWorld).invert():this.matrixWorldInverse.compose(Js,$s,on.set(1,1,1)).invert()}updateWorldMatrix(e,t,n=!1){super.updateWorldMatrix(e,t,n),this.matrixWorld.decompose(Js,$s,on),on.x===1&&on.y===1&&on.z===1?this.matrixWorldInverse.copy(this.matrixWorld).invert():this.matrixWorldInverse.compose(Js,$s,on.set(1,1,1)).invert()}clone(){return new this.constructor().copy(this)}},Nn=new N,Lo=new Re,Do=new Re,Rt=class extends hs{constructor(e=50,t=1,n=.1,s=2e3){super(),this.isPerspectiveCamera=!0,this.type="PerspectiveCamera",this.fov=e,this.zoom=1,this.near=n,this.far=s,this.focus=10,this.aspect=t,this.view=null,this.filmGauge=35,this.filmOffset=0,this.updateProjectionMatrix()}copy(e,t){return super.copy(e,t),this.fov=e.fov,this.zoom=e.zoom,this.near=e.near,this.far=e.far,this.focus=e.focus,this.aspect=e.aspect,this.view=e.view===null?null:Object.assign({},e.view),this.filmGauge=e.filmGauge,this.filmOffset=e.filmOffset,this}setFocalLength(e){let t=.5*this.getFilmHeight()/e;this.fov=hr*2*Math.atan(t),this.updateProjectionMatrix()}getFocalLength(){let e=Math.tan(L0*.5*this.fov);return .5*this.getFilmHeight()/e}getEffectiveFOV(){return hr*2*Math.atan(Math.tan(L0*.5*this.fov)/this.zoom)}getFilmWidth(){return this.filmGauge*Math.min(this.aspect,1)}getFilmHeight(){return this.filmGauge/Math.max(this.aspect,1)}getViewBounds(e,t,n){Nn.set(-1,-1,.5).applyMatrix4(this.projectionMatrixInverse),t.set(Nn.x,Nn.y).multiplyScalar(-e/Nn.z),Nn.set(1,1,.5).applyMatrix4(this.projectionMatrixInverse),n.set(Nn.x,Nn.y).multiplyScalar(-e/Nn.z)}getViewSize(e,t){return this.getViewBounds(e,Lo,Do),t.subVectors(Do,Lo)}setViewOffset(e,t,n,s,r,a){this.aspect=e/t,this.view===null&&(this.view={enabled:!0,fullWidth:1,fullHeight:1,offsetX:0,offsetY:0,width:1,height:1}),this.view.enabled=!0,this.view.fullWidth=e,this.view.fullHeight=t,this.view.offsetX=n,this.view.offsetY=s,this.view.width=r,this.view.height=a,this.updateProjectionMatrix()}clearViewOffset(){this.view!==null&&(this.view.enabled=!1),this.updateProjectionMatrix()}updateProjectionMatrix(){let e=this.near,t=e*Math.tan(L0*.5*this.fov)/this.zoom,n=2*t,s=this.aspect*n,r=-.5*s,a=this.view;if(this.view!==null&&this.view.enabled){let c=a.fullWidth,l=a.fullHeight;r+=a.offsetX*s/c,t-=a.offsetY*n/l,s*=a.width/c,n*=a.height/l}let o=this.filmOffset;o!==0&&(r+=e*o/this.getFilmWidth()),this.projectionMatrix.makePerspective(r,r+s,t,t-n,e,this.far,this.coordinateSystem,this.reversedDepth),this.projectionMatrixInverse.copy(this.projectionMatrix).invert()}toJSON(e){let t=super.toJSON(e);return t.object.fov=this.fov,t.object.zoom=this.zoom,t.object.near=this.near,t.object.far=this.far,t.object.focus=this.focus,t.object.aspect=this.aspect,this.view!==null&&(t.object.view=Object.assign({},this.view)),t.object.filmGauge=this.filmGauge,t.object.filmOffset=this.filmOffset,t}};var si=class extends hs{constructor(e=-1,t=1,n=1,s=-1,r=.1,a=2e3){super(),this.isOrthographicCamera=!0,this.type="OrthographicCamera",this.zoom=1,this.view=null,this.left=e,this.right=t,this.top=n,this.bottom=s,this.near=r,this.far=a,this.updateProjectionMatrix()}copy(e,t){return super.copy(e,t),this.left=e.left,this.right=e.right,this.top=e.top,this.bottom=e.bottom,this.near=e.near,this.far=e.far,this.zoom=e.zoom,this.view=e.view===null?null:Object.assign({},e.view),this}setViewOffset(e,t,n,s,r,a){this.view===null&&(this.view={enabled:!0,fullWidth:1,fullHeight:1,offsetX:0,offsetY:0,width:1,height:1}),this.view.enabled=!0,this.view.fullWidth=e,this.view.fullHeight=t,this.view.offsetX=n,this.view.offsetY=s,this.view.width=r,this.view.height=a,this.updateProjectionMatrix()}clearViewOffset(){this.view!==null&&(this.view.enabled=!1),this.updateProjectionMatrix()}updateProjectionMatrix(){let e=(this.right-this.left)/(2*this.zoom),t=(this.top-this.bottom)/(2*this.zoom),n=(this.right+this.left)/2,s=(this.top+this.bottom)/2,r=n-e,a=n+e,o=s+t,c=s-t;if(this.view!==null&&this.view.enabled){let l=(this.right-this.left)/this.view.fullWidth/this.zoom,u=(this.top-this.bottom)/this.view.fullHeight/this.zoom;r+=l*this.view.offsetX,a=r+l*this.view.width,o-=u*this.view.offsetY,c=o-u*this.view.height}this.projectionMatrix.makeOrthographic(r,a,o,c,this.near,this.far,this.coordinateSystem,this.reversedDepth),this.projectionMatrixInverse.copy(this.projectionMatrix).invert()}toJSON(e){let t=super.toJSON(e);return t.object.zoom=this.zoom,t.object.left=this.left,t.object.right=this.right,t.object.top=this.top,t.object.bottom=this.bottom,t.object.near=this.near,t.object.far=this.far,this.view!==null&&(t.object.view=Object.assign({},this.view)),t}};var Si=-90,bi=1,Rr=class extends kt{constructor(e,t,n){super(),this.type="CubeCamera",this.renderTarget=n,this.coordinateSystem=null,this.activeMipmapLevel=0;let s=new Rt(Si,bi,e,t);s.layers=this.layers,this.add(s);let r=new Rt(Si,bi,e,t);r.layers=this.layers,this.add(r);let a=new Rt(Si,bi,e,t);a.layers=this.layers,this.add(a);let o=new Rt(Si,bi,e,t);o.layers=this.layers,this.add(o);let c=new Rt(Si,bi,e,t);c.layers=this.layers,this.add(c);let l=new Rt(Si,bi,e,t);l.layers=this.layers,this.add(l)}updateCoordinateSystem(){let e=this.coordinateSystem,t=this.children.concat(),[n,s,r,a,o,c]=t;for(let l of t)this.remove(l);if(e===Qt)n.up.set(0,1,0),n.lookAt(1,0,0),s.up.set(0,1,0),s.lookAt(-1,0,0),r.up.set(0,0,-1),r.lookAt(0,1,0),a.up.set(0,0,1),a.lookAt(0,-1,0),o.up.set(0,1,0),o.lookAt(0,0,1),c.up.set(0,1,0),c.lookAt(0,0,-1);else if(e===Yi)n.up.set(0,-1,0),n.lookAt(-1,0,0),s.up.set(0,-1,0),s.lookAt(1,0,0),r.up.set(0,0,1),r.lookAt(0,1,0),a.up.set(0,0,-1),a.lookAt(0,-1,0),o.up.set(0,-1,0),o.lookAt(0,0,1),c.up.set(0,-1,0),c.lookAt(0,0,-1);else throw new Error("THREE.CubeCamera.updateCoordinateSystem(): Invalid coordinate system: "+e);for(let l of t)this.add(l),l.updateMatrixWorld()}update(e,t){this.parent===null&&this.updateMatrixWorld();let{renderTarget:n,activeMipmapLevel:s}=this;this.coordinateSystem!==e.coordinateSystem&&(this.coordinateSystem=e.coordinateSystem,this.updateCoordinateSystem());let[r,a,o,c,l,u]=this.children,f=e.getRenderTarget(),h=e.getActiveCubeFace(),g=e.getActiveMipmapLevel(),_=e.xr.enabled;e.xr.enabled=!1;let M=n.texture.generateMipmaps;n.texture.generateMipmaps=!1;let m=!1;e.isWebGLRenderer===!0?m=e.state.buffers.depth.getReversed():m=e.reversedDepthBuffer,e.setRenderTarget(n,0,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,r),e.setRenderTarget(n,1,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,a),e.setRenderTarget(n,2,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,o),e.setRenderTarget(n,3,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,c),e.setRenderTarget(n,4,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,l),n.texture.generateMipmaps=M,e.setRenderTarget(n,5,s),m&&e.autoClear===!1&&e.clearDepth(),e.render(t,u),e.setRenderTarget(f,h,g),e.xr.enabled=_,n.texture.needsPMREMUpdate=!0}},Pr=class extends Rt{constructor(e=[]){super(),this.isArrayCamera=!0,this.isMultiViewCamera=!1,this.cameras=e}},us=class{constructor(){this._previousTime=0,this._currentTime=0,this._startTime=performance.now(),this._delta=0,this._elapsed=0,this._timescale=1,this._document=null,this._pageVisibilityHandler=null}connect(e){this._document=e,e.hidden!==void 0&&(this._pageVisibilityHandler=Ec.bind(this),e.addEventListener("visibilitychange",this._pageVisibilityHandler,!1))}disconnect(){this._pageVisibilityHandler!==null&&(this._document.removeEventListener("visibilitychange",this._pageVisibilityHandler),this._pageVisibilityHandler=null),this._document=null}getDelta(){return this._delta/1e3}getElapsed(){return this._elapsed/1e3}getTimescale(){return this._timescale}setTimescale(e){return this._timescale=e,this}reset(){return this._currentTime=performance.now()-this._startTime,this}dispose(){this.disconnect()}update(e){return this._pageVisibilityHandler!==null&&this._document.hidden===!0?this._delta=0:(this._previousTime=this._currentTime,this._currentTime=(e!==void 0?e:performance.now())-this._startTime,this._delta=(this._currentTime-this._previousTime)*this._timescale,this._elapsed+=this._delta),this}};function Ec(){this._document.hidden===!1&&this.reset()}var Da="\\[\\]\\.:\\/",Ac=new RegExp("["+Da+"]","g"),Ua="[^"+Da+"]",wc="[^"+Da.replace("\\.","")+"]",Cc=/((?:WC+[\/:])*)/.source.replace("WC",Ua),Rc=/(WCOD+)?/.source.replace("WCOD",wc),Pc=/(?:\.(WC+)(?:\[(.+)\])?)?/.source.replace("WC",Ua),Ic=/\.(WC+)(?:\[(.+)\])?/.source.replace("WC",Ua),Lc=new RegExp("^"+Cc+Rc+Pc+Ic+"$"),Dc=["material","materials","bones","map"],la=class{constructor(e,t,n){let s=n||et.parseTrackName(t);this._targetGroup=e,this._bindings=e.subscribe_(t,s)}getValue(e,t){this.bind();let n=this._targetGroup.nCachedObjects_,s=this._bindings[n];s!==void 0&&s.getValue(e,t)}setValue(e,t){let n=this._bindings;for(let s=this._targetGroup.nCachedObjects_,r=n.length;s!==r;++s)n[s].setValue(e,t)}bind(){let e=this._bindings;for(let t=this._targetGroup.nCachedObjects_,n=e.length;t!==n;++t)e[t].bind()}unbind(){let e=this._bindings;for(let t=this._targetGroup.nCachedObjects_,n=e.length;t!==n;++t)e[t].unbind()}},et=class i{constructor(e,t,n){this.path=t,this.parsedPath=n||i.parseTrackName(t),this.node=i.findNode(e,this.parsedPath.nodeName),this.rootNode=e,this.getValue=this._getValue_unbound,this.setValue=this._setValue_unbound}static create(e,t,n){return e&&e.isAnimationObjectGroup?new i.Composite(e,t,n):new i(e,t,n)}static sanitizeNodeName(e){return e.replace(/\s/g,"_").replace(Ac,"")}static parseTrackName(e){let t=Lc.exec(e);if(t===null)throw new Error("THREE.PropertyBinding: Cannot parse trackName: "+e);let n={nodeName:t[2],objectName:t[3],objectIndex:t[4],propertyName:t[5],propertyIndex:t[6]},s=n.nodeName&&n.nodeName.lastIndexOf(".");if(s!==void 0&&s!==-1){let r=n.nodeName.substring(s+1);Dc.indexOf(r)!==-1&&(n.nodeName=n.nodeName.substring(0,s),n.objectName=r)}if(n.propertyName===null||n.propertyName.length===0)throw new Error("THREE.PropertyBinding: can not parse propertyName from trackName: "+e);return n}static findNode(e,t){if(t===void 0||t===""||t==="."||t===-1||t===e.name||t===e.uuid)return e;if(e.skeleton){let n=e.skeleton.getBoneByName(t);if(n!==void 0)return n}if(e.children){let n=function(r){for(let a=0;a<r.length;a++){let o=r[a];if(o.name===t||o.uuid===t)return o;let c=n(o.children);if(c)return c}return null},s=n(e.children);if(s)return s}return null}_getValue_unavailable(){}_setValue_unavailable(){}_getValue_direct(e,t){e[t]=this.targetObject[this.propertyName]}_getValue_array(e,t){let n=this.resolvedProperty;for(let s=0,r=n.length;s!==r;++s)e[t++]=n[s]}_getValue_arrayElement(e,t){e[t]=this.resolvedProperty[this.propertyIndex]}_getValue_toArray(e,t){this.resolvedProperty.toArray(e,t)}_setValue_direct(e,t){this.targetObject[this.propertyName]=e[t]}_setValue_direct_setNeedsUpdate(e,t){this.targetObject[this.propertyName]=e[t],this.targetObject.needsUpdate=!0}_setValue_direct_setMatrixWorldNeedsUpdate(e,t){this.targetObject[this.propertyName]=e[t],this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_array(e,t){let n=this.resolvedProperty;for(let s=0,r=n.length;s!==r;++s)n[s]=e[t++]}_setValue_array_setNeedsUpdate(e,t){let n=this.resolvedProperty;for(let s=0,r=n.length;s!==r;++s)n[s]=e[t++];this.targetObject.needsUpdate=!0}_setValue_array_setMatrixWorldNeedsUpdate(e,t){let n=this.resolvedProperty;for(let s=0,r=n.length;s!==r;++s)n[s]=e[t++];this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_arrayElement(e,t){this.resolvedProperty[this.propertyIndex]=e[t]}_setValue_arrayElement_setNeedsUpdate(e,t){this.resolvedProperty[this.propertyIndex]=e[t],this.targetObject.needsUpdate=!0}_setValue_arrayElement_setMatrixWorldNeedsUpdate(e,t){this.resolvedProperty[this.propertyIndex]=e[t],this.targetObject.matrixWorldNeedsUpdate=!0}_setValue_fromArray(e,t){this.resolvedProperty.fromArray(e,t)}_setValue_fromArray_setNeedsUpdate(e,t){this.resolvedProperty.fromArray(e,t),this.targetObject.needsUpdate=!0}_setValue_fromArray_setMatrixWorldNeedsUpdate(e,t){this.resolvedProperty.fromArray(e,t),this.targetObject.matrixWorldNeedsUpdate=!0}_getValue_unbound(e,t){this.bind(),this.getValue(e,t)}_setValue_unbound(e,t){this.bind(),this.setValue(e,t)}bind(){let e=this.node,t=this.parsedPath,n=t.objectName,s=t.propertyName,r=t.propertyIndex;if(e||(e=i.findNode(this.rootNode,t.nodeName),this.node=e),this.getValue=this._getValue_unavailable,this.setValue=this._setValue_unavailable,!e){we("PropertyBinding: No target node found for track: "+this.path+".");return}if(n){let l=t.objectIndex;switch(n){case"materials":if(!e.material){Ce("PropertyBinding: Can not bind to material as node does not have a material.",this);return}if(!e.material.materials){Ce("PropertyBinding: Can not bind to material.materials as node.material does not have a materials array.",this);return}e=e.material.materials;break;case"bones":if(!e.skeleton){Ce("PropertyBinding: Can not bind to bones as node does not have a skeleton.",this);return}e=e.skeleton.bones;for(let u=0;u<e.length;u++)if(e[u].name===l){l=u;break}break;case"map":if("map"in e){e=e.map;break}if(!e.material){Ce("PropertyBinding: Can not bind to material as node does not have a material.",this);return}if(!e.material.map){Ce("PropertyBinding: Can not bind to material.map as node.material does not have a map.",this);return}e=e.material.map;break;default:if(e[n]===void 0){Ce("PropertyBinding: Can not bind to objectName of node undefined.",this);return}e=e[n]}if(l!==void 0){if(e[l]===void 0){Ce("PropertyBinding: Trying to bind to objectIndex of objectName, but is undefined.",this,e);return}e=e[l]}}let a=e[s];if(a===void 0){let l=t.nodeName;Ce("PropertyBinding: Trying to update property for track: "+l+"."+s+" but it wasn't found.",e);return}let o=this.Versioning.None;this.targetObject=e,e.isMaterial===!0?o=this.Versioning.NeedsUpdate:e.isObject3D===!0&&(o=this.Versioning.MatrixWorldNeedsUpdate);let c=this.BindingType.Direct;if(r!==void 0){if(s==="morphTargetInfluences"){if(!e.geometry){Ce("PropertyBinding: Can not bind to morphTargetInfluences because node does not have a geometry.",this);return}if(!e.geometry.morphAttributes){Ce("PropertyBinding: Can not bind to morphTargetInfluences because node does not have a geometry.morphAttributes.",this);return}e.morphTargetDictionary[r]!==void 0&&(r=e.morphTargetDictionary[r])}c=this.BindingType.ArrayElement,this.resolvedProperty=a,this.propertyIndex=r}else a.fromArray!==void 0&&a.toArray!==void 0?(c=this.BindingType.HasFromToArray,this.resolvedProperty=a):Array.isArray(a)?(c=this.BindingType.EntireArray,this.resolvedProperty=a):this.propertyName=s;this.getValue=this.GetterByBindingType[c],this.setValue=this.SetterByBindingTypeAndVersioning[c][o]}unbind(){this.node=null,this.getValue=this._getValue_unbound,this.setValue=this._setValue_unbound}};et.Composite=la;et.prototype.BindingType={Direct:0,EntireArray:1,ArrayElement:2,HasFromToArray:3};et.prototype.Versioning={None:0,NeedsUpdate:1,MatrixWorldNeedsUpdate:2};et.prototype.GetterByBindingType=[et.prototype._getValue_direct,et.prototype._getValue_array,et.prototype._getValue_arrayElement,et.prototype._getValue_toArray];et.prototype.SetterByBindingTypeAndVersioning=[[et.prototype._setValue_direct,et.prototype._setValue_direct_setNeedsUpdate,et.prototype._setValue_direct_setMatrixWorldNeedsUpdate],[et.prototype._setValue_array,et.prototype._setValue_array_setNeedsUpdate,et.prototype._setValue_array_setMatrixWorldNeedsUpdate],[et.prototype._setValue_arrayElement,et.prototype._setValue_arrayElement_setNeedsUpdate,et.prototype._setValue_arrayElement_setMatrixWorldNeedsUpdate],[et.prototype._setValue_fromArray,et.prototype._setValue_fromArray_setNeedsUpdate,et.prototype._setValue_fromArray_setMatrixWorldNeedsUpdate]];var Up=new Float32Array(1);var Va=class Va{constructor(e,t,n,s){this.elements=[1,0,0,1],e!==void 0&&this.set(e,t,n,s)}identity(){return this.set(1,0,0,1),this}fromArray(e,t=0){for(let n=0;n<4;n++)this.elements[n]=e[n+t];return this}set(e,t,n,s){let r=this.elements;return r[0]=e,r[2]=t,r[1]=n,r[3]=s,this}};Va.prototype.isMatrix2=!0;var ca=Va;function Na(i,e,t,n){let s=Uc(n);switch(t){case Aa:return i*e;case Ca:return i*e/s.components*s.byteLength;case Br:return i*e/s.components*s.byteLength;case Yn:return i*e*2/s.components*s.byteLength;case zr:return i*e*2/s.components*s.byteLength;case wa:return i*e*3/s.components*s.byteLength;case Zt:return i*e*4/s.components*s.byteLength;case Vr:return i*e*4/s.components*s.byteLength;case gs:case _s:return Math.floor((i+3)/4)*Math.floor((e+3)/4)*8;case xs:case vs:return Math.floor((i+3)/4)*Math.floor((e+3)/4)*16;case Gr:case Wr:return Math.max(i,16)*Math.max(e,8)/4;case kr:case Hr:return Math.max(i,8)*Math.max(e,8)/2;case Xr:case qr:case Zr:case Jr:return Math.floor((i+3)/4)*Math.floor((e+3)/4)*8;case Yr:case ys:case $r:return Math.floor((i+3)/4)*Math.floor((e+3)/4)*16;case Kr:return Math.floor((i+3)/4)*Math.floor((e+3)/4)*16;case Qr:return Math.floor((i+4)/5)*Math.floor((e+3)/4)*16;case jr:return Math.floor((i+4)/5)*Math.floor((e+4)/5)*16;case e0:return Math.floor((i+5)/6)*Math.floor((e+4)/5)*16;case t0:return Math.floor((i+5)/6)*Math.floor((e+5)/6)*16;case n0:return Math.floor((i+7)/8)*Math.floor((e+4)/5)*16;case i0:return Math.floor((i+7)/8)*Math.floor((e+5)/6)*16;case s0:return Math.floor((i+7)/8)*Math.floor((e+7)/8)*16;case r0:return Math.floor((i+9)/10)*Math.floor((e+4)/5)*16;case a0:return Math.floor((i+9)/10)*Math.floor((e+5)/6)*16;case o0:return Math.floor((i+9)/10)*Math.floor((e+7)/8)*16;case l0:return Math.floor((i+9)/10)*Math.floor((e+9)/10)*16;case c0:return Math.floor((i+11)/12)*Math.floor((e+9)/10)*16;case h0:return Math.floor((i+11)/12)*Math.floor((e+11)/12)*16;case u0:case d0:case f0:return Math.ceil(i/4)*Math.ceil(e/4)*16;case p0:case m0:return Math.ceil(i/4)*Math.ceil(e/4)*8;case Ms:case g0:return Math.ceil(i/4)*Math.ceil(e/4)*16}throw new Error(`Unable to determine texture byte length for ${t} format.`)}function Uc(i){switch(i){case Ht:case Sa:return{byteLength:1,components:1};case Ii:case ba:case It:return{byteLength:2,components:1};case Fr:case Or:return{byteLength:2,components:4};case en:case Nr:case tn:return{byteLength:4,components:1};case Ta:case Ea:return{byteLength:4,components:3}}throw new Error(`THREE.TextureUtils: Unknown texture type ${i}.`)}typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("register",{detail:{revision:"185"}}));typeof window<"u"&&(window.__THREE__?we("WARNING: Multiple instances of Three.js being imported."):window.__THREE__="185");function Vl(){let i=null,e=!1,t=null,n=null;function s(r,a){t(r,a),n=i.requestAnimationFrame(s)}return{start:function(){e!==!0&&t!==null&&i!==null&&(n=i.requestAnimationFrame(s),e=!0)},stop:function(){i!==null&&i.cancelAnimationFrame(n),e=!1},setAnimationLoop:function(r){t=r},setContext:function(r){i=r}}}function Fc(i){let e=new WeakMap;function t(o,c){let l=o.array,u=o.usage,f=l.byteLength,h=i.createBuffer();i.bindBuffer(c,h),i.bufferData(c,l,u),o.onUploadCallback();let g;if(l instanceof Float32Array)g=i.FLOAT;else if(typeof Float16Array<"u"&&l instanceof Float16Array)g=i.HALF_FLOAT;else if(l instanceof Uint16Array)o.isFloat16BufferAttribute?g=i.HALF_FLOAT:g=i.UNSIGNED_SHORT;else if(l instanceof Int16Array)g=i.SHORT;else if(l instanceof Uint32Array)g=i.UNSIGNED_INT;else if(l instanceof Int32Array)g=i.INT;else if(l instanceof Int8Array)g=i.BYTE;else if(l instanceof Uint8Array)g=i.UNSIGNED_BYTE;else if(l instanceof Uint8ClampedArray)g=i.UNSIGNED_BYTE;else throw new Error("THREE.WebGLAttributes: Unsupported buffer data format: "+l);return{buffer:h,type:g,bytesPerElement:l.BYTES_PER_ELEMENT,version:o.version,size:f}}function n(o,c,l){let u=c.array,f=c.updateRanges;if(i.bindBuffer(l,o),f.length===0)i.bufferSubData(l,0,u);else{f.sort((g,_)=>g.start-_.start);let h=0;for(let g=1;g<f.length;g++){let _=f[h],M=f[g];M.start<=_.start+_.count+1?_.count=Math.max(_.count,M.start+M.count-_.start):(++h,f[h]=M)}f.length=h+1;for(let g=0,_=f.length;g<_;g++){let M=f[g];i.bufferSubData(l,M.start*u.BYTES_PER_ELEMENT,u,M.start,M.count)}c.clearUpdateRanges()}c.onUploadCallback()}function s(o){return o.isInterleavedBufferAttribute&&(o=o.data),e.get(o)}function r(o){o.isInterleavedBufferAttribute&&(o=o.data);let c=e.get(o);c&&(i.deleteBuffer(c.buffer),e.delete(o))}function a(o,c){if(o.isInterleavedBufferAttribute&&(o=o.data),o.isGLBufferAttribute){let u=e.get(o);(!u||u.version<o.version)&&e.set(o,{buffer:o.buffer,type:o.type,bytesPerElement:o.elementSize,version:o.version});return}let l=e.get(o);if(l===void 0)e.set(o,t(o,c));else if(l.version<o.version){if(l.size!==o.array.byteLength)throw new Error("THREE.WebGLAttributes: The size of the buffer attribute's array buffer does not match the original size. Resizing buffer attributes is not supported.");n(l.buffer,o,c),l.version=o.version}}return{get:s,remove:r,update:a}}var Oc=`#ifdef USE_ALPHAHASH
	if ( diffuseColor.a < getAlphaHashThreshold( vPosition ) ) discard;
#endif`,Bc=`#ifdef USE_ALPHAHASH
	const float ALPHA_HASH_SCALE = 0.05;
	float hash2D( vec2 value ) {
		return fract( 1.0e4 * sin( 17.0 * value.x + 0.1 * value.y ) * ( 0.1 + abs( sin( 13.0 * value.y + value.x ) ) ) );
	}
	float hash3D( vec3 value ) {
		return hash2D( vec2( hash2D( value.xy ), value.z ) );
	}
	float getAlphaHashThreshold( vec3 position ) {
		float maxDeriv = max(
			length( dFdx( position.xyz ) ),
			length( dFdy( position.xyz ) )
		);
		float pixScale = 1.0 / ( ALPHA_HASH_SCALE * maxDeriv );
		vec2 pixScales = vec2(
			exp2( floor( log2( pixScale ) ) ),
			exp2( ceil( log2( pixScale ) ) )
		);
		vec2 alpha = vec2(
			hash3D( floor( pixScales.x * position.xyz ) ),
			hash3D( floor( pixScales.y * position.xyz ) )
		);
		float lerpFactor = fract( log2( pixScale ) );
		float x = ( 1.0 - lerpFactor ) * alpha.x + lerpFactor * alpha.y;
		float a = min( lerpFactor, 1.0 - lerpFactor );
		vec3 cases = vec3(
			x * x / ( 2.0 * a * ( 1.0 - a ) ),
			( x - 0.5 * a ) / ( 1.0 - a ),
			1.0 - ( ( 1.0 - x ) * ( 1.0 - x ) / ( 2.0 * a * ( 1.0 - a ) ) )
		);
		float threshold = ( x < ( 1.0 - a ) )
			? ( ( x < a ) ? cases.x : cases.y )
			: cases.z;
		return clamp( threshold , 1.0e-6, 1.0 );
	}
#endif`,zc=`#ifdef USE_ALPHAMAP
	diffuseColor.a *= texture2D( alphaMap, vAlphaMapUv ).g;
#endif`,Vc=`#ifdef USE_ALPHAMAP
	uniform sampler2D alphaMap;
#endif`,kc=`#ifdef USE_ALPHATEST
	#ifdef ALPHA_TO_COVERAGE
	diffuseColor.a = smoothstep( alphaTest, alphaTest + fwidth( diffuseColor.a ), diffuseColor.a );
	if ( diffuseColor.a == 0.0 ) discard;
	#else
	if ( diffuseColor.a < alphaTest ) discard;
	#endif
#endif`,Gc=`#ifdef USE_ALPHATEST
	uniform float alphaTest;
#endif`,Hc=`#ifdef USE_AOMAP
	float ambientOcclusion = ( texture2D( aoMap, vAoMapUv ).r - 1.0 ) * aoMapIntensity + 1.0;
	reflectedLight.indirectDiffuse *= ambientOcclusion;
	#if defined( USE_CLEARCOAT ) 
		clearcoatSpecularIndirect *= ambientOcclusion;
	#endif
	#if defined( USE_SHEEN ) 
		sheenSpecularIndirect *= ambientOcclusion;
	#endif
	#if defined( USE_ENVMAP ) && defined( STANDARD )
		float dotNV = saturate( dot( geometryNormal, geometryViewDir ) );
		reflectedLight.indirectSpecular *= computeSpecularOcclusion( dotNV, ambientOcclusion, material.roughness );
	#endif
#endif`,Wc=`#ifdef USE_AOMAP
	uniform sampler2D aoMap;
	uniform float aoMapIntensity;
#endif`,Xc=`#ifdef USE_BATCHING
	#if ! defined( GL_ANGLE_multi_draw )
	#define gl_DrawID _gl_DrawID
	uniform int _gl_DrawID;
	#endif
	uniform highp sampler2D batchingTexture;
	uniform highp usampler2D batchingIdTexture;
	mat4 getBatchingMatrix( const in float i ) {
		int size = textureSize( batchingTexture, 0 ).x;
		int j = int( i ) * 4;
		int x = j % size;
		int y = j / size;
		vec4 v1 = texelFetch( batchingTexture, ivec2( x, y ), 0 );
		vec4 v2 = texelFetch( batchingTexture, ivec2( x + 1, y ), 0 );
		vec4 v3 = texelFetch( batchingTexture, ivec2( x + 2, y ), 0 );
		vec4 v4 = texelFetch( batchingTexture, ivec2( x + 3, y ), 0 );
		return mat4( v1, v2, v3, v4 );
	}
	float getIndirectIndex( const in int i ) {
		int size = textureSize( batchingIdTexture, 0 ).x;
		int x = i % size;
		int y = i / size;
		return float( texelFetch( batchingIdTexture, ivec2( x, y ), 0 ).r );
	}
#endif
#ifdef USE_BATCHING_COLOR
	uniform sampler2D batchingColorTexture;
	vec4 getBatchingColor( const in float i ) {
		int size = textureSize( batchingColorTexture, 0 ).x;
		int j = int( i );
		int x = j % size;
		int y = j / size;
		return texelFetch( batchingColorTexture, ivec2( x, y ), 0 );
	}
#endif`,qc=`#ifdef USE_BATCHING
	mat4 batchingMatrix = getBatchingMatrix( getIndirectIndex( gl_DrawID ) );
#endif`,Yc=`vec3 transformed = vec3( position );
#ifdef USE_ALPHAHASH
	vPosition = vec3( position );
#endif`,Zc=`vec3 objectNormal = vec3( normal );
#ifdef USE_TANGENT
	vec3 objectTangent = vec3( tangent.xyz );
#endif`,Jc=`float G_BlinnPhong_Implicit( ) {
	return 0.25;
}
float D_BlinnPhong( const in float shininess, const in float dotNH ) {
	return RECIPROCAL_PI * ( shininess * 0.5 + 1.0 ) * pow( dotNH, shininess );
}
vec3 BRDF_BlinnPhong( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in vec3 specularColor, const in float shininess ) {
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNH = saturate( dot( normal, halfDir ) );
	float dotVH = saturate( dot( viewDir, halfDir ) );
	vec3 F = F_Schlick( specularColor, 1.0, dotVH );
	float G = G_BlinnPhong_Implicit( );
	float D = D_BlinnPhong( shininess, dotNH );
	return F * ( G * D );
} // validated`,$c=`#ifdef USE_IRIDESCENCE
	const mat3 XYZ_TO_REC709 = mat3(
		 3.2404542, -0.9692660,  0.0556434,
		-1.5371385,  1.8760108, -0.2040259,
		-0.4985314,  0.0415560,  1.0572252
	);
	vec3 Fresnel0ToIor( vec3 fresnel0 ) {
		vec3 sqrtF0 = sqrt( fresnel0 );
		return ( vec3( 1.0 ) + sqrtF0 ) / ( vec3( 1.0 ) - sqrtF0 );
	}
	vec3 IorToFresnel0( vec3 transmittedIor, float incidentIor ) {
		return pow2( ( transmittedIor - vec3( incidentIor ) ) / ( transmittedIor + vec3( incidentIor ) ) );
	}
	float IorToFresnel0( float transmittedIor, float incidentIor ) {
		return pow2( ( transmittedIor - incidentIor ) / ( transmittedIor + incidentIor ));
	}
	vec3 evalSensitivity( float OPD, vec3 shift ) {
		float phase = 2.0 * PI * OPD * 1.0e-9;
		vec3 val = vec3( 5.4856e-13, 4.4201e-13, 5.2481e-13 );
		vec3 pos = vec3( 1.6810e+06, 1.7953e+06, 2.2084e+06 );
		vec3 var = vec3( 4.3278e+09, 9.3046e+09, 6.6121e+09 );
		vec3 xyz = val * sqrt( 2.0 * PI * var ) * cos( pos * phase + shift ) * exp( - pow2( phase ) * var );
		xyz.x += 9.7470e-14 * sqrt( 2.0 * PI * 4.5282e+09 ) * cos( 2.2399e+06 * phase + shift[ 0 ] ) * exp( - 4.5282e+09 * pow2( phase ) );
		xyz /= 1.0685e-7;
		vec3 rgb = XYZ_TO_REC709 * xyz;
		return rgb;
	}
	vec3 evalIridescence( float outsideIOR, float eta2, float cosTheta1, float thinFilmThickness, vec3 baseF0 ) {
		vec3 I;
		float iridescenceIOR = mix( outsideIOR, eta2, smoothstep( 0.0, 0.03, thinFilmThickness ) );
		float sinTheta2Sq = pow2( outsideIOR / iridescenceIOR ) * ( 1.0 - pow2( cosTheta1 ) );
		float cosTheta2Sq = 1.0 - sinTheta2Sq;
		if ( cosTheta2Sq < 0.0 ) {
			return vec3( 1.0 );
		}
		float cosTheta2 = sqrt( cosTheta2Sq );
		float R0 = IorToFresnel0( iridescenceIOR, outsideIOR );
		float R12 = F_Schlick( R0, 1.0, cosTheta1 );
		float T121 = 1.0 - R12;
		float phi12 = 0.0;
		if ( iridescenceIOR < outsideIOR ) phi12 = PI;
		float phi21 = PI - phi12;
		vec3 baseIOR = Fresnel0ToIor( clamp( baseF0, 0.0, 0.9999 ) );		vec3 R1 = IorToFresnel0( baseIOR, iridescenceIOR );
		vec3 R23 = F_Schlick( R1, 1.0, cosTheta2 );
		vec3 phi23 = vec3( 0.0 );
		if ( baseIOR[ 0 ] < iridescenceIOR ) phi23[ 0 ] = PI;
		if ( baseIOR[ 1 ] < iridescenceIOR ) phi23[ 1 ] = PI;
		if ( baseIOR[ 2 ] < iridescenceIOR ) phi23[ 2 ] = PI;
		float OPD = 2.0 * iridescenceIOR * thinFilmThickness * cosTheta2;
		vec3 phi = vec3( phi21 ) + phi23;
		vec3 R123 = clamp( R12 * R23, 1e-5, 0.9999 );
		vec3 r123 = sqrt( R123 );
		vec3 Rs = pow2( T121 ) * R23 / ( vec3( 1.0 ) - R123 );
		vec3 C0 = R12 + Rs;
		I = C0;
		vec3 Cm = Rs - T121;
		for ( int m = 1; m <= 2; ++ m ) {
			Cm *= r123;
			vec3 Sm = 2.0 * evalSensitivity( float( m ) * OPD, float( m ) * phi );
			I += Cm * Sm;
		}
		return max( I, vec3( 0.0 ) );
	}
#endif`,Kc=`#ifdef USE_BUMPMAP
	uniform sampler2D bumpMap;
	uniform float bumpScale;
	vec2 dHdxy_fwd() {
		vec2 dSTdx = dFdx( vBumpMapUv );
		vec2 dSTdy = dFdy( vBumpMapUv );
		float Hll = bumpScale * texture2D( bumpMap, vBumpMapUv ).x;
		float dBx = bumpScale * texture2D( bumpMap, vBumpMapUv + dSTdx ).x - Hll;
		float dBy = bumpScale * texture2D( bumpMap, vBumpMapUv + dSTdy ).x - Hll;
		return vec2( dBx, dBy );
	}
	vec3 perturbNormalArb( vec3 surf_pos, vec3 surf_norm, vec2 dHdxy, float faceDirection ) {
		vec3 vSigmaX = normalize( dFdx( surf_pos.xyz ) );
		vec3 vSigmaY = normalize( dFdy( surf_pos.xyz ) );
		vec3 vN = surf_norm;
		vec3 R1 = cross( vSigmaY, vN );
		vec3 R2 = cross( vN, vSigmaX );
		float fDet = dot( vSigmaX, R1 ) * faceDirection;
		vec3 vGrad = sign( fDet ) * ( dHdxy.x * R1 + dHdxy.y * R2 );
		return normalize( abs( fDet ) * surf_norm - vGrad );
	}
#endif`,Qc=`#if NUM_CLIPPING_PLANES > 0
	vec4 plane;
	#ifdef ALPHA_TO_COVERAGE
		float distanceToPlane, distanceGradient;
		float clipOpacity = 1.0;
		#pragma unroll_loop_start
		for ( int i = 0; i < UNION_CLIPPING_PLANES; i ++ ) {
			plane = clippingPlanes[ i ];
			distanceToPlane = - dot( vClipPosition, plane.xyz ) + plane.w;
			distanceGradient = fwidth( distanceToPlane ) / 2.0;
			clipOpacity *= smoothstep( - distanceGradient, distanceGradient, distanceToPlane );
			if ( clipOpacity == 0.0 ) discard;
		}
		#pragma unroll_loop_end
		#if UNION_CLIPPING_PLANES < NUM_CLIPPING_PLANES
			float unionClipOpacity = 1.0;
			#pragma unroll_loop_start
			for ( int i = UNION_CLIPPING_PLANES; i < NUM_CLIPPING_PLANES; i ++ ) {
				plane = clippingPlanes[ i ];
				distanceToPlane = - dot( vClipPosition, plane.xyz ) + plane.w;
				distanceGradient = fwidth( distanceToPlane ) / 2.0;
				unionClipOpacity *= 1.0 - smoothstep( - distanceGradient, distanceGradient, distanceToPlane );
			}
			#pragma unroll_loop_end
			clipOpacity *= 1.0 - unionClipOpacity;
		#endif
		diffuseColor.a *= clipOpacity;
		if ( diffuseColor.a == 0.0 ) discard;
	#else
		#pragma unroll_loop_start
		for ( int i = 0; i < UNION_CLIPPING_PLANES; i ++ ) {
			plane = clippingPlanes[ i ];
			if ( dot( vClipPosition, plane.xyz ) > plane.w ) discard;
		}
		#pragma unroll_loop_end
		#if UNION_CLIPPING_PLANES < NUM_CLIPPING_PLANES
			bool clipped = true;
			#pragma unroll_loop_start
			for ( int i = UNION_CLIPPING_PLANES; i < NUM_CLIPPING_PLANES; i ++ ) {
				plane = clippingPlanes[ i ];
				clipped = ( dot( vClipPosition, plane.xyz ) > plane.w ) && clipped;
			}
			#pragma unroll_loop_end
			if ( clipped ) discard;
		#endif
	#endif
#endif`,jc=`#if NUM_CLIPPING_PLANES > 0
	varying vec3 vClipPosition;
	uniform vec4 clippingPlanes[ NUM_CLIPPING_PLANES ];
#endif`,eh=`#if NUM_CLIPPING_PLANES > 0
	varying vec3 vClipPosition;
#endif`,th=`#if NUM_CLIPPING_PLANES > 0
	vClipPosition = - mvPosition.xyz;
#endif`,nh=`#if defined( USE_COLOR ) || defined( USE_COLOR_ALPHA )
	diffuseColor *= vColor;
#endif`,ih=`#if defined( USE_COLOR ) || defined( USE_COLOR_ALPHA )
	varying vec4 vColor;
#endif`,sh=`#if defined( USE_COLOR ) || defined( USE_COLOR_ALPHA ) || defined( USE_INSTANCING_COLOR ) || defined( USE_BATCHING_COLOR )
	varying vec4 vColor;
#endif`,rh=`#if defined( USE_COLOR ) || defined( USE_COLOR_ALPHA ) || defined( USE_INSTANCING_COLOR ) || defined( USE_BATCHING_COLOR )
	vColor = vec4( 1.0 );
#endif
#ifdef USE_COLOR_ALPHA
	vColor *= color;
#elif defined( USE_COLOR )
	vColor.rgb *= color;
#endif
#ifdef USE_INSTANCING_COLOR
	vColor.rgb *= instanceColor.rgb;
#endif
#ifdef USE_BATCHING_COLOR
	vColor *= getBatchingColor( getIndirectIndex( gl_DrawID ) );
#endif`,ah=`#define PI 3.141592653589793
#define PI2 6.283185307179586
#define PI_HALF 1.5707963267948966
#define RECIPROCAL_PI 0.3183098861837907
#define RECIPROCAL_PI2 0.15915494309189535
#define EPSILON 1e-6
#ifndef saturate
#define saturate( a ) clamp( a, 0.0, 1.0 )
#endif
#define whiteComplement( a ) ( 1.0 - saturate( a ) )
float pow2( const in float x ) { return x*x; }
vec3 pow2( const in vec3 x ) { return x*x; }
float pow3( const in float x ) { return x*x*x; }
float pow4( const in float x ) { float x2 = x*x; return x2*x2; }
float max3( const in vec3 v ) { return max( max( v.x, v.y ), v.z ); }
float average( const in vec3 v ) { return dot( v, vec3( 0.3333333 ) ); }
highp float rand( const in vec2 uv ) {
	const highp float a = 12.9898, b = 78.233, c = 43758.5453;
	highp float dt = dot( uv.xy, vec2( a,b ) ), sn = mod( dt, PI );
	return fract( sin( sn ) * c );
}
#ifdef HIGH_PRECISION
	float precisionSafeLength( vec3 v ) { return length( v ); }
#else
	float precisionSafeLength( vec3 v ) {
		float maxComponent = max3( abs( v ) );
		return length( v / maxComponent ) * maxComponent;
	}
#endif
struct IncidentLight {
	vec3 color;
	vec3 direction;
	bool visible;
};
struct ReflectedLight {
	vec3 directDiffuse;
	vec3 directSpecular;
	vec3 indirectDiffuse;
	vec3 indirectSpecular;
};
#ifdef USE_ALPHAHASH
	varying vec3 vPosition;
#endif
vec3 transformDirection( in vec3 dir, in mat4 matrix ) {
	return normalize( ( matrix * vec4( dir, 0.0 ) ).xyz );
}
#define inverseTransformDirection transformDirectionByInverseViewMatrix
vec3 transformNormalByInverseViewMatrix( in vec3 normal, in mat4 viewMatrix ) {
	return normalize( ( vec4( normal, 0.0 ) * viewMatrix ).xyz );
}
vec3 transformDirectionByInverseViewMatrix( in vec3 dir, in mat4 viewMatrix ) {
	return normalize( ( vec4( dir, 0.0 ) * viewMatrix ).xyz );
}
bool isPerspectiveMatrix( mat4 m ) {
	return m[ 2 ][ 3 ] == - 1.0;
}
vec2 equirectUv( in vec3 dir ) {
	float u = atan( dir.z, dir.x ) * RECIPROCAL_PI2 + 0.5;
	float v = asin( clamp( dir.y, - 1.0, 1.0 ) ) * RECIPROCAL_PI + 0.5;
	return vec2( u, v );
}
vec3 BRDF_Lambert( const in vec3 diffuseColor ) {
	return RECIPROCAL_PI * diffuseColor;
}
vec3 F_Schlick( const in vec3 f0, const in float f90, const in float dotVH ) {
	float fresnel = exp2( ( - 5.55473 * dotVH - 6.98316 ) * dotVH );
	return f0 * ( 1.0 - fresnel ) + ( f90 * fresnel );
}
float F_Schlick( const in float f0, const in float f90, const in float dotVH ) {
	float fresnel = exp2( ( - 5.55473 * dotVH - 6.98316 ) * dotVH );
	return f0 * ( 1.0 - fresnel ) + ( f90 * fresnel );
} // validated`,oh=`#ifdef ENVMAP_TYPE_CUBE_UV
	#define cubeUV_minMipLevel 4.0
	#define cubeUV_minTileSize 16.0
	float getFace( vec3 direction ) {
		vec3 absDirection = abs( direction );
		float face = - 1.0;
		if ( absDirection.x > absDirection.z ) {
			if ( absDirection.x > absDirection.y )
				face = direction.x > 0.0 ? 0.0 : 3.0;
			else
				face = direction.y > 0.0 ? 1.0 : 4.0;
		} else {
			if ( absDirection.z > absDirection.y )
				face = direction.z > 0.0 ? 2.0 : 5.0;
			else
				face = direction.y > 0.0 ? 1.0 : 4.0;
		}
		return face;
	}
	vec2 getUV( vec3 direction, float face ) {
		vec2 uv;
		if ( face == 0.0 ) {
			uv = vec2( direction.z, direction.y ) / abs( direction.x );
		} else if ( face == 1.0 ) {
			uv = vec2( - direction.x, - direction.z ) / abs( direction.y );
		} else if ( face == 2.0 ) {
			uv = vec2( - direction.x, direction.y ) / abs( direction.z );
		} else if ( face == 3.0 ) {
			uv = vec2( - direction.z, direction.y ) / abs( direction.x );
		} else if ( face == 4.0 ) {
			uv = vec2( - direction.x, direction.z ) / abs( direction.y );
		} else {
			uv = vec2( direction.x, direction.y ) / abs( direction.z );
		}
		return 0.5 * ( uv + 1.0 );
	}
	vec3 bilinearCubeUV( sampler2D envMap, vec3 direction, float mipInt ) {
		float face = getFace( direction );
		float filterInt = max( cubeUV_minMipLevel - mipInt, 0.0 );
		mipInt = max( mipInt, cubeUV_minMipLevel );
		float faceSize = exp2( mipInt );
		highp vec2 uv = getUV( direction, face ) * ( faceSize - 2.0 ) + 1.0;
		if ( face > 2.0 ) {
			uv.y += faceSize;
			face -= 3.0;
		}
		uv.x += face * faceSize;
		uv.x += filterInt * 3.0 * cubeUV_minTileSize;
		uv.y += 4.0 * ( exp2( CUBEUV_MAX_MIP ) - faceSize );
		uv.x *= CUBEUV_TEXEL_WIDTH;
		uv.y *= CUBEUV_TEXEL_HEIGHT;
		#ifdef texture2DGradEXT
			return texture2DGradEXT( envMap, uv, vec2( 0.0 ), vec2( 0.0 ) ).rgb;
		#else
			return texture2D( envMap, uv ).rgb;
		#endif
	}
	#define cubeUV_r0 1.0
	#define cubeUV_m0 - 2.0
	#define cubeUV_r1 0.8
	#define cubeUV_m1 - 1.0
	#define cubeUV_r4 0.4
	#define cubeUV_m4 2.0
	#define cubeUV_r5 0.305
	#define cubeUV_m5 3.0
	#define cubeUV_r6 0.21
	#define cubeUV_m6 4.0
	float roughnessToMip( float roughness ) {
		float mip = 0.0;
		if ( roughness >= cubeUV_r1 ) {
			mip = ( cubeUV_r0 - roughness ) * ( cubeUV_m1 - cubeUV_m0 ) / ( cubeUV_r0 - cubeUV_r1 ) + cubeUV_m0;
		} else if ( roughness >= cubeUV_r4 ) {
			mip = ( cubeUV_r1 - roughness ) * ( cubeUV_m4 - cubeUV_m1 ) / ( cubeUV_r1 - cubeUV_r4 ) + cubeUV_m1;
		} else if ( roughness >= cubeUV_r5 ) {
			mip = ( cubeUV_r4 - roughness ) * ( cubeUV_m5 - cubeUV_m4 ) / ( cubeUV_r4 - cubeUV_r5 ) + cubeUV_m4;
		} else if ( roughness >= cubeUV_r6 ) {
			mip = ( cubeUV_r5 - roughness ) * ( cubeUV_m6 - cubeUV_m5 ) / ( cubeUV_r5 - cubeUV_r6 ) + cubeUV_m5;
		} else {
			mip = - 2.0 * log2( 1.16 * roughness );		}
		return mip;
	}
	vec4 textureCubeUV( sampler2D envMap, vec3 sampleDir, float roughness ) {
		float mip = clamp( roughnessToMip( roughness ), cubeUV_m0, CUBEUV_MAX_MIP );
		float mipF = fract( mip );
		float mipInt = floor( mip );
		vec3 color0 = bilinearCubeUV( envMap, sampleDir, mipInt );
		if ( mipF == 0.0 ) {
			return vec4( color0, 1.0 );
		} else {
			vec3 color1 = bilinearCubeUV( envMap, sampleDir, mipInt + 1.0 );
			return vec4( mix( color0, color1, mipF ), 1.0 );
		}
	}
#endif`,lh=`vec3 transformedNormal = objectNormal;
#ifdef USE_TANGENT
	vec3 transformedTangent = objectTangent;
#endif
#ifdef USE_BATCHING
	mat3 bm = mat3( batchingMatrix );
	transformedNormal /= vec3( dot( bm[ 0 ], bm[ 0 ] ), dot( bm[ 1 ], bm[ 1 ] ), dot( bm[ 2 ], bm[ 2 ] ) );
	transformedNormal = bm * transformedNormal;
	#ifdef USE_TANGENT
		transformedTangent = bm * transformedTangent;
	#endif
#endif
#ifdef USE_INSTANCING
	mat3 im = mat3( instanceMatrix );
	transformedNormal /= vec3( dot( im[ 0 ], im[ 0 ] ), dot( im[ 1 ], im[ 1 ] ), dot( im[ 2 ], im[ 2 ] ) );
	transformedNormal = im * transformedNormal;
	#ifdef USE_TANGENT
		transformedTangent = im * transformedTangent;
	#endif
#endif
transformedNormal = normalMatrix * transformedNormal;
#ifdef FLIP_SIDED
	transformedNormal = - transformedNormal;
#endif
#ifdef USE_TANGENT
	transformedTangent = ( modelViewMatrix * vec4( transformedTangent, 0.0 ) ).xyz;
#endif`,ch=`#ifdef USE_DISPLACEMENTMAP
	uniform sampler2D displacementMap;
	uniform float displacementScale;
	uniform float displacementBias;
#endif`,hh=`#ifdef USE_DISPLACEMENTMAP
	transformed += normalize( objectNormal ) * ( texture2D( displacementMap, vDisplacementMapUv ).x * displacementScale + displacementBias );
#endif`,uh=`#ifdef USE_EMISSIVEMAP
	vec4 emissiveColor = texture2D( emissiveMap, vEmissiveMapUv );
	#ifdef DECODE_VIDEO_TEXTURE_EMISSIVE
		emissiveColor = sRGBTransferEOTF( emissiveColor );
	#endif
	totalEmissiveRadiance *= emissiveColor.rgb;
#endif`,dh=`#ifdef USE_EMISSIVEMAP
	uniform sampler2D emissiveMap;
#endif`,fh="gl_FragColor = linearToOutputTexel( gl_FragColor );",ph=`vec4 LinearTransferOETF( in vec4 value ) {
	return value;
}
vec4 sRGBTransferEOTF( in vec4 value ) {
	return vec4( mix( pow( value.rgb * 0.9478672986 + vec3( 0.0521327014 ), vec3( 2.4 ) ), value.rgb * 0.0773993808, vec3( lessThanEqual( value.rgb, vec3( 0.04045 ) ) ) ), value.a );
}
vec4 sRGBTransferOETF( in vec4 value ) {
	return vec4( mix( pow( value.rgb, vec3( 0.41666 ) ) * 1.055 - vec3( 0.055 ), value.rgb * 12.92, vec3( lessThanEqual( value.rgb, vec3( 0.0031308 ) ) ) ), value.a );
}`,mh=`#ifdef USE_ENVMAP
	#ifdef ENV_WORLDPOS
		vec3 cameraToFrag;
		if ( isOrthographic ) {
			cameraToFrag = normalize( vec3( - viewMatrix[ 0 ][ 2 ], - viewMatrix[ 1 ][ 2 ], - viewMatrix[ 2 ][ 2 ] ) );
		} else {
			cameraToFrag = normalize( vWorldPosition - cameraPosition );
		}
		vec3 worldNormal = transformNormalByInverseViewMatrix( normal, viewMatrix );
		#ifdef ENVMAP_MODE_REFLECTION
			vec3 reflectVec = reflect( cameraToFrag, worldNormal );
		#else
			vec3 reflectVec = refract( cameraToFrag, worldNormal, refractionRatio );
		#endif
	#else
		vec3 reflectVec = vReflect;
	#endif
	#ifdef ENVMAP_TYPE_CUBE
		vec4 envColor = textureCube( envMap, envMapRotation * reflectVec );
		#ifdef ENVMAP_BLENDING_MULTIPLY
			outgoingLight = mix( outgoingLight, outgoingLight * envColor.xyz, specularStrength * reflectivity );
		#elif defined( ENVMAP_BLENDING_MIX )
			outgoingLight = mix( outgoingLight, envColor.xyz, specularStrength * reflectivity );
		#elif defined( ENVMAP_BLENDING_ADD )
			outgoingLight += envColor.xyz * specularStrength * reflectivity;
		#endif
	#endif
#endif`,gh=`#ifdef USE_ENVMAP
	uniform float envMapIntensity;
	uniform mat3 envMapRotation;
	#ifdef ENVMAP_TYPE_CUBE
		uniform samplerCube envMap;
	#else
		uniform sampler2D envMap;
	#endif
#endif`,_h=`#ifdef USE_ENVMAP
	uniform float reflectivity;
	#if defined( USE_BUMPMAP ) || defined( USE_NORMALMAP ) || defined( PHONG ) || defined( LAMBERT )
		#define ENV_WORLDPOS
	#endif
	#ifdef ENV_WORLDPOS
		varying vec3 vWorldPosition;
		uniform float refractionRatio;
	#else
		varying vec3 vReflect;
	#endif
#endif`,xh=`#ifdef USE_ENVMAP
	#if defined( USE_BUMPMAP ) || defined( USE_NORMALMAP ) || defined( PHONG ) || defined( LAMBERT )
		#define ENV_WORLDPOS
	#endif
	#ifdef ENV_WORLDPOS
		
		varying vec3 vWorldPosition;
	#else
		varying vec3 vReflect;
		uniform float refractionRatio;
	#endif
#endif`,vh=`#ifdef USE_ENVMAP
	#ifdef ENV_WORLDPOS
		vWorldPosition = worldPosition.xyz;
	#else
		vec3 cameraToVertex;
		if ( isOrthographic ) {
			cameraToVertex = normalize( vec3( - viewMatrix[ 0 ][ 2 ], - viewMatrix[ 1 ][ 2 ], - viewMatrix[ 2 ][ 2 ] ) );
		} else {
			cameraToVertex = normalize( worldPosition.xyz - cameraPosition );
		}
		vec3 worldNormal = transformNormalByInverseViewMatrix( transformedNormal, viewMatrix );
		#ifdef ENVMAP_MODE_REFLECTION
			vReflect = reflect( cameraToVertex, worldNormal );
		#else
			vReflect = refract( cameraToVertex, worldNormal, refractionRatio );
		#endif
	#endif
#endif`,yh=`#ifdef USE_FOG
	vFogDepth = - mvPosition.z;
#endif`,Mh=`#ifdef USE_FOG
	varying float vFogDepth;
#endif`,Sh=`#ifdef USE_FOG
	#ifdef FOG_EXP2
		float fogFactor = 1.0 - exp( - fogDensity * fogDensity * vFogDepth * vFogDepth );
	#else
		float fogFactor = smoothstep( fogNear, fogFar, vFogDepth );
	#endif
	gl_FragColor.rgb = mix( gl_FragColor.rgb, fogColor, fogFactor );
#endif`,bh=`#ifdef USE_FOG
	uniform vec3 fogColor;
	varying float vFogDepth;
	#ifdef FOG_EXP2
		uniform float fogDensity;
	#else
		uniform float fogNear;
		uniform float fogFar;
	#endif
#endif`,Th=`#ifdef USE_GRADIENTMAP
	uniform sampler2D gradientMap;
#endif
vec3 getGradientIrradiance( vec3 normal, vec3 lightDirection ) {
	float dotNL = dot( normal, lightDirection );
	vec2 coord = vec2( dotNL * 0.5 + 0.5, 0.0 );
	#ifdef USE_GRADIENTMAP
		return vec3( texture2D( gradientMap, coord ).r );
	#else
		vec2 fw = fwidth( coord ) * 0.5;
		return mix( vec3( 0.7 ), vec3( 1.0 ), smoothstep( 0.7 - fw.x, 0.7 + fw.x, coord.x ) );
	#endif
}`,Eh=`#ifdef USE_LIGHTMAP
	uniform sampler2D lightMap;
	uniform float lightMapIntensity;
#endif`,Ah=`LambertMaterial material;
material.diffuseColor = diffuseColor.rgb;
material.specularStrength = specularStrength;`,wh=`varying vec3 vViewPosition;
struct LambertMaterial {
	vec3 diffuseColor;
	float specularStrength;
};
void RE_Direct_Lambert( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in LambertMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectDiffuse_Lambert( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in LambertMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_Lambert
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Lambert`,Ch=`uniform bool receiveShadow;
uniform vec3 ambientLightColor;
#if defined( USE_LIGHT_PROBES )
	uniform vec3 lightProbe[ 9 ];
#endif
vec3 shGetIrradianceAt( in vec3 normal, in vec3 shCoefficients[ 9 ] ) {
	float x = normal.x, y = normal.y, z = normal.z;
	vec3 result = shCoefficients[ 0 ] * 0.886227;
	result += shCoefficients[ 1 ] * 2.0 * 0.511664 * y;
	result += shCoefficients[ 2 ] * 2.0 * 0.511664 * z;
	result += shCoefficients[ 3 ] * 2.0 * 0.511664 * x;
	result += shCoefficients[ 4 ] * 2.0 * 0.429043 * x * y;
	result += shCoefficients[ 5 ] * 2.0 * 0.429043 * y * z;
	result += shCoefficients[ 6 ] * ( 0.743125 * z * z - 0.247708 );
	result += shCoefficients[ 7 ] * 2.0 * 0.429043 * x * z;
	result += shCoefficients[ 8 ] * 0.429043 * ( x * x - y * y );
	return result;
}
vec3 getLightProbeIrradiance( const in vec3 lightProbe[ 9 ], const in vec3 normal ) {
	vec3 worldNormal = transformNormalByInverseViewMatrix( normal, viewMatrix );
	vec3 irradiance = shGetIrradianceAt( worldNormal, lightProbe );
	return irradiance;
}
vec3 getAmbientLightIrradiance( const in vec3 ambientLightColor ) {
	vec3 irradiance = ambientLightColor;
	return irradiance;
}
float getDistanceAttenuation( const in float lightDistance, const in float cutoffDistance, const in float decayExponent ) {
	float distanceFalloff = 1.0 / max( pow( lightDistance, decayExponent ), 0.01 );
	if ( cutoffDistance > 0.0 ) {
		distanceFalloff *= pow2( saturate( 1.0 - pow4( lightDistance / cutoffDistance ) ) );
	}
	return distanceFalloff;
}
float getSpotAttenuation( const in float coneCosine, const in float penumbraCosine, const in float angleCosine ) {
	return smoothstep( coneCosine, penumbraCosine, angleCosine );
}
#if NUM_DIR_LIGHTS > 0
	struct DirectionalLight {
		vec3 direction;
		vec3 color;
	};
	uniform DirectionalLight directionalLights[ NUM_DIR_LIGHTS ];
	void getDirectionalLightInfo( const in DirectionalLight directionalLight, out IncidentLight light ) {
		light.color = directionalLight.color;
		light.direction = directionalLight.direction;
		light.visible = true;
	}
#endif
#if NUM_POINT_LIGHTS > 0
	struct PointLight {
		vec3 position;
		vec3 color;
		float distance;
		float decay;
	};
	uniform PointLight pointLights[ NUM_POINT_LIGHTS ];
	void getPointLightInfo( const in PointLight pointLight, const in vec3 geometryPosition, out IncidentLight light ) {
		vec3 lVector = pointLight.position - geometryPosition;
		light.direction = normalize( lVector );
		float lightDistance = length( lVector );
		light.color = pointLight.color;
		light.color *= getDistanceAttenuation( lightDistance, pointLight.distance, pointLight.decay );
		light.visible = ( light.color != vec3( 0.0 ) );
	}
#endif
#if NUM_SPOT_LIGHTS > 0
	struct SpotLight {
		vec3 position;
		vec3 direction;
		vec3 color;
		float distance;
		float decay;
		float coneCos;
		float penumbraCos;
	};
	uniform SpotLight spotLights[ NUM_SPOT_LIGHTS ];
	void getSpotLightInfo( const in SpotLight spotLight, const in vec3 geometryPosition, out IncidentLight light ) {
		vec3 lVector = spotLight.position - geometryPosition;
		light.direction = normalize( lVector );
		float angleCos = dot( light.direction, spotLight.direction );
		float spotAttenuation = getSpotAttenuation( spotLight.coneCos, spotLight.penumbraCos, angleCos );
		if ( spotAttenuation > 0.0 ) {
			float lightDistance = length( lVector );
			light.color = spotLight.color * spotAttenuation;
			light.color *= getDistanceAttenuation( lightDistance, spotLight.distance, spotLight.decay );
			light.visible = ( light.color != vec3( 0.0 ) );
		} else {
			light.color = vec3( 0.0 );
			light.visible = false;
		}
	}
#endif
#if NUM_RECT_AREA_LIGHTS > 0
	struct RectAreaLight {
		vec3 color;
		vec3 position;
		vec3 halfWidth;
		vec3 halfHeight;
	};
	uniform sampler2D ltc_1;	uniform sampler2D ltc_2;
	uniform RectAreaLight rectAreaLights[ NUM_RECT_AREA_LIGHTS ];
#endif
#if NUM_HEMI_LIGHTS > 0
	struct HemisphereLight {
		vec3 direction;
		vec3 skyColor;
		vec3 groundColor;
	};
	uniform HemisphereLight hemisphereLights[ NUM_HEMI_LIGHTS ];
	vec3 getHemisphereLightIrradiance( const in HemisphereLight hemiLight, const in vec3 normal ) {
		float dotNL = dot( normal, hemiLight.direction );
		float hemiDiffuseWeight = 0.5 * dotNL + 0.5;
		vec3 irradiance = mix( hemiLight.groundColor, hemiLight.skyColor, hemiDiffuseWeight );
		return irradiance;
	}
#endif
#include <lightprobes_pars_fragment>`,Rh=`#ifdef USE_ENVMAP
	vec3 getIBLIrradiance( const in vec3 normal ) {
		#ifdef ENVMAP_TYPE_CUBE_UV
			vec3 worldNormal = transformNormalByInverseViewMatrix( normal, viewMatrix );
			vec4 envMapColor = textureCubeUV( envMap, envMapRotation * worldNormal, 1.0 );
			return PI * envMapColor.rgb * envMapIntensity;
		#else
			return vec3( 0.0 );
		#endif
	}
	vec3 getIBLRadiance( const in vec3 viewDir, const in vec3 normal, const in float roughness ) {
		#ifdef ENVMAP_TYPE_CUBE_UV
			vec3 reflectVec = reflect( - viewDir, normal );
			reflectVec = normalize( mix( reflectVec, normal, pow4( roughness ) ) );
			reflectVec = transformDirectionByInverseViewMatrix( reflectVec, viewMatrix );
			vec4 envMapColor = textureCubeUV( envMap, envMapRotation * reflectVec, roughness );
			return envMapColor.rgb * envMapIntensity;
		#else
			return vec3( 0.0 );
		#endif
	}
	#ifdef USE_ANISOTROPY
		vec3 getIBLAnisotropyRadiance( const in vec3 viewDir, const in vec3 normal, const in float roughness, const in vec3 bitangent, const in float anisotropy ) {
			#ifdef ENVMAP_TYPE_CUBE_UV
				vec3 bentNormal = cross( bitangent, viewDir );
				bentNormal = normalize( cross( bentNormal, bitangent ) );
				bentNormal = normalize( mix( bentNormal, normal, pow2( pow2( 1.0 - anisotropy * ( 1.0 - roughness ) ) ) ) );
				return getIBLRadiance( viewDir, bentNormal, roughness );
			#else
				return vec3( 0.0 );
			#endif
		}
	#endif
#endif`,Ph=`ToonMaterial material;
material.diffuseColor = diffuseColor.rgb;`,Ih=`varying vec3 vViewPosition;
struct ToonMaterial {
	vec3 diffuseColor;
};
void RE_Direct_Toon( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in ToonMaterial material, inout ReflectedLight reflectedLight ) {
	vec3 irradiance = getGradientIrradiance( geometryNormal, directLight.direction ) * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
void RE_IndirectDiffuse_Toon( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in ToonMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_Toon
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Toon`,Lh=`BlinnPhongMaterial material;
material.diffuseColor = diffuseColor.rgb;
material.specularColor = specular;
material.specularShininess = shininess;
material.specularStrength = specularStrength;`,Dh=`varying vec3 vViewPosition;
struct BlinnPhongMaterial {
	vec3 diffuseColor;
	vec3 specularColor;
	float specularShininess;
	float specularStrength;
};
void RE_Direct_BlinnPhong( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in BlinnPhongMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
	reflectedLight.directSpecular += irradiance * BRDF_BlinnPhong( directLight.direction, geometryViewDir, geometryNormal, material.specularColor, material.specularShininess ) * material.specularStrength;
}
void RE_IndirectDiffuse_BlinnPhong( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in BlinnPhongMaterial material, inout ReflectedLight reflectedLight ) {
	reflectedLight.indirectDiffuse += irradiance * BRDF_Lambert( material.diffuseColor );
}
#define RE_Direct				RE_Direct_BlinnPhong
#define RE_IndirectDiffuse		RE_IndirectDiffuse_BlinnPhong`,Uh=`PhysicalMaterial material;
material.diffuseColor = diffuseColor.rgb;
material.diffuseContribution = diffuseColor.rgb * ( 1.0 - metalnessFactor );
material.metalness = metalnessFactor;
vec3 dxy = max( abs( dFdx( nonPerturbedNormal ) ), abs( dFdy( nonPerturbedNormal ) ) );
float geometryRoughness = max( max( dxy.x, dxy.y ), dxy.z );
material.roughness = max( roughnessFactor, 0.0525 );material.roughness += geometryRoughness;
material.roughness = min( material.roughness, 1.0 );
#ifdef IOR
	material.ior = ior;
	#ifdef USE_SPECULAR
		float specularIntensityFactor = specularIntensity;
		vec3 specularColorFactor = specularColor;
		#ifdef USE_SPECULAR_COLORMAP
			specularColorFactor *= texture2D( specularColorMap, vSpecularColorMapUv ).rgb;
		#endif
		#ifdef USE_SPECULAR_INTENSITYMAP
			specularIntensityFactor *= texture2D( specularIntensityMap, vSpecularIntensityMapUv ).a;
		#endif
		material.specularF90 = mix( specularIntensityFactor, 1.0, metalnessFactor );
	#else
		float specularIntensityFactor = 1.0;
		vec3 specularColorFactor = vec3( 1.0 );
		material.specularF90 = 1.0;
	#endif
	material.specularColor = min( pow2( ( material.ior - 1.0 ) / ( material.ior + 1.0 ) ) * specularColorFactor, vec3( 1.0 ) ) * specularIntensityFactor;
	material.specularColorBlended = mix( material.specularColor, diffuseColor.rgb, metalnessFactor );
#else
	material.specularColor = vec3( 0.04 );
	material.specularColorBlended = mix( material.specularColor, diffuseColor.rgb, metalnessFactor );
	material.specularF90 = 1.0;
#endif
#ifdef USE_CLEARCOAT
	material.clearcoat = clearcoat;
	material.clearcoatRoughness = clearcoatRoughness;
	material.clearcoatF0 = vec3( 0.04 );
	material.clearcoatF90 = 1.0;
	#ifdef USE_CLEARCOATMAP
		material.clearcoat *= texture2D( clearcoatMap, vClearcoatMapUv ).x;
	#endif
	#ifdef USE_CLEARCOAT_ROUGHNESSMAP
		material.clearcoatRoughness *= texture2D( clearcoatRoughnessMap, vClearcoatRoughnessMapUv ).y;
	#endif
	material.clearcoat = saturate( material.clearcoat );	material.clearcoatRoughness = max( material.clearcoatRoughness, 0.0525 );
	material.clearcoatRoughness += geometryRoughness;
	material.clearcoatRoughness = min( material.clearcoatRoughness, 1.0 );
#endif
#ifdef USE_DISPERSION
	material.dispersion = dispersion;
#endif
#ifdef USE_IRIDESCENCE
	material.iridescence = iridescence;
	material.iridescenceIOR = iridescenceIOR;
	#ifdef USE_IRIDESCENCEMAP
		material.iridescence *= texture2D( iridescenceMap, vIridescenceMapUv ).r;
	#endif
	#ifdef USE_IRIDESCENCE_THICKNESSMAP
		material.iridescenceThickness = (iridescenceThicknessMaximum - iridescenceThicknessMinimum) * texture2D( iridescenceThicknessMap, vIridescenceThicknessMapUv ).g + iridescenceThicknessMinimum;
	#else
		material.iridescenceThickness = iridescenceThicknessMaximum;
	#endif
#endif
#ifdef USE_SHEEN
	material.sheenColor = sheenColor;
	#ifdef USE_SHEEN_COLORMAP
		material.sheenColor *= texture2D( sheenColorMap, vSheenColorMapUv ).rgb;
	#endif
	material.sheenRoughness = clamp( sheenRoughness, 0.0001, 1.0 );
	#ifdef USE_SHEEN_ROUGHNESSMAP
		material.sheenRoughness *= texture2D( sheenRoughnessMap, vSheenRoughnessMapUv ).a;
	#endif
#endif
#ifdef USE_ANISOTROPY
	#ifdef USE_ANISOTROPYMAP
		mat2 anisotropyMat = mat2( anisotropyVector.x, anisotropyVector.y, - anisotropyVector.y, anisotropyVector.x );
		vec3 anisotropyPolar = texture2D( anisotropyMap, vAnisotropyMapUv ).rgb;
		vec2 anisotropyV = anisotropyMat * normalize( 2.0 * anisotropyPolar.rg - vec2( 1.0 ) ) * anisotropyPolar.b;
	#else
		vec2 anisotropyV = anisotropyVector;
	#endif
	material.anisotropy = length( anisotropyV );
	if( material.anisotropy == 0.0 ) {
		anisotropyV = vec2( 1.0, 0.0 );
	} else {
		anisotropyV /= material.anisotropy;
		material.anisotropy = saturate( material.anisotropy );
	}
	material.alphaT = mix( pow2( material.roughness ), 1.0, pow2( material.anisotropy ) );
	material.anisotropyT = tbn[ 0 ] * anisotropyV.x + tbn[ 1 ] * anisotropyV.y;
	material.anisotropyB = tbn[ 1 ] * anisotropyV.x - tbn[ 0 ] * anisotropyV.y;
#endif`,Nh=`uniform sampler2D dfgLUT;
struct PhysicalMaterial {
	vec3 diffuseColor;
	vec3 diffuseContribution;
	vec3 specularColor;
	vec3 specularColorBlended;
	float roughness;
	float metalness;
	float specularF90;
	float dispersion;
	#ifdef USE_CLEARCOAT
		float clearcoat;
		float clearcoatRoughness;
		vec3 clearcoatF0;
		float clearcoatF90;
	#endif
	#ifdef USE_IRIDESCENCE
		float iridescence;
		float iridescenceIOR;
		float iridescenceThickness;
		vec3 iridescenceFresnel;
		vec3 iridescenceF0;
		vec3 iridescenceFresnelDielectric;
		vec3 iridescenceFresnelMetallic;
	#endif
	#ifdef USE_SHEEN
		vec3 sheenColor;
		float sheenRoughness;
	#endif
	#ifdef IOR
		float ior;
	#endif
	#ifdef USE_TRANSMISSION
		float transmission;
		float transmissionAlpha;
		float thickness;
		float attenuationDistance;
		vec3 attenuationColor;
	#endif
	#ifdef USE_ANISOTROPY
		float anisotropy;
		float alphaT;
		vec3 anisotropyT;
		vec3 anisotropyB;
	#endif
};
vec3 clearcoatSpecularDirect = vec3( 0.0 );
vec3 clearcoatSpecularIndirect = vec3( 0.0 );
vec3 sheenSpecularDirect = vec3( 0.0 );
vec3 sheenSpecularIndirect = vec3(0.0 );
vec3 Schlick_to_F0( const in vec3 f, const in float f90, const in float dotVH ) {
    float x = clamp( 1.0 - dotVH, 0.0, 1.0 );
    float x2 = x * x;
    float x5 = clamp( x * x2 * x2, 0.0, 0.9999 );
    return ( f - vec3( f90 ) * x5 ) / ( 1.0 - x5 );
}
float V_GGX_SmithCorrelated( const in float alpha, const in float dotNL, const in float dotNV ) {
	float a2 = pow2( alpha );
	float gv = dotNL * sqrt( a2 + ( 1.0 - a2 ) * pow2( dotNV ) );
	float gl = dotNV * sqrt( a2 + ( 1.0 - a2 ) * pow2( dotNL ) );
	return 0.5 / max( gv + gl, EPSILON );
}
float D_GGX( const in float alpha, const in float dotNH ) {
	float a2 = pow2( alpha );
	float denom = pow2( dotNH ) * ( a2 - 1.0 ) + 1.0;
	return RECIPROCAL_PI * a2 / pow2( denom );
}
#ifdef USE_ANISOTROPY
	float V_GGX_SmithCorrelated_Anisotropic( const in float alphaT, const in float alphaB, const in float dotTV, const in float dotBV, const in float dotTL, const in float dotBL, const in float dotNV, const in float dotNL ) {
		float gv = dotNL * length( vec3( alphaT * dotTV, alphaB * dotBV, dotNV ) );
		float gl = dotNV * length( vec3( alphaT * dotTL, alphaB * dotBL, dotNL ) );
		return 0.5 / max( gv + gl, EPSILON );
	}
	float D_GGX_Anisotropic( const in float alphaT, const in float alphaB, const in float dotNH, const in float dotTH, const in float dotBH ) {
		float a2 = alphaT * alphaB;
		highp vec3 v = vec3( alphaB * dotTH, alphaT * dotBH, a2 * dotNH );
		highp float v2 = dot( v, v );
		float w2 = a2 / v2;
		return RECIPROCAL_PI * a2 * pow2 ( w2 );
	}
#endif
#ifdef USE_CLEARCOAT
	vec3 BRDF_GGX_Clearcoat( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in PhysicalMaterial material) {
		vec3 f0 = material.clearcoatF0;
		float f90 = material.clearcoatF90;
		float roughness = material.clearcoatRoughness;
		float alpha = pow2( roughness );
		vec3 halfDir = normalize( lightDir + viewDir );
		float dotNL = saturate( dot( normal, lightDir ) );
		float dotNV = saturate( dot( normal, viewDir ) );
		float dotNH = saturate( dot( normal, halfDir ) );
		float dotVH = saturate( dot( viewDir, halfDir ) );
		vec3 F = F_Schlick( f0, f90, dotVH );
		float V = V_GGX_SmithCorrelated( alpha, dotNL, dotNV );
		float D = D_GGX( alpha, dotNH );
		return F * ( V * D );
	}
#endif
vec3 BRDF_GGX( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in PhysicalMaterial material ) {
	vec3 f0 = material.specularColorBlended;
	float f90 = material.specularF90;
	float roughness = material.roughness;
	float alpha = pow2( roughness );
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNL = saturate( dot( normal, lightDir ) );
	float dotNV = saturate( dot( normal, viewDir ) );
	float dotNH = saturate( dot( normal, halfDir ) );
	float dotVH = saturate( dot( viewDir, halfDir ) );
	vec3 F = F_Schlick( f0, f90, dotVH );
	#ifdef USE_IRIDESCENCE
		F = mix( F, material.iridescenceFresnel, material.iridescence );
	#endif
	#ifdef USE_ANISOTROPY
		float dotTL = dot( material.anisotropyT, lightDir );
		float dotTV = dot( material.anisotropyT, viewDir );
		float dotTH = dot( material.anisotropyT, halfDir );
		float dotBL = dot( material.anisotropyB, lightDir );
		float dotBV = dot( material.anisotropyB, viewDir );
		float dotBH = dot( material.anisotropyB, halfDir );
		float V = V_GGX_SmithCorrelated_Anisotropic( material.alphaT, alpha, dotTV, dotBV, dotTL, dotBL, dotNV, dotNL );
		float D = D_GGX_Anisotropic( material.alphaT, alpha, dotNH, dotTH, dotBH );
	#else
		float V = V_GGX_SmithCorrelated( alpha, dotNL, dotNV );
		float D = D_GGX( alpha, dotNH );
	#endif
	return F * ( V * D );
}
vec2 LTC_Uv( const in vec3 N, const in vec3 V, const in float roughness ) {
	const float LUT_SIZE = 64.0;
	const float LUT_SCALE = ( LUT_SIZE - 1.0 ) / LUT_SIZE;
	const float LUT_BIAS = 0.5 / LUT_SIZE;
	float dotNV = saturate( dot( N, V ) );
	vec2 uv = vec2( roughness, sqrt( 1.0 - dotNV ) );
	uv = uv * LUT_SCALE + LUT_BIAS;
	return uv;
}
float LTC_ClippedSphereFormFactor( const in vec3 f ) {
	float l = length( f );
	return max( ( l * l + f.z ) / ( l + 1.0 ), 0.0 );
}
vec3 LTC_EdgeVectorFormFactor( const in vec3 v1, const in vec3 v2 ) {
	float x = dot( v1, v2 );
	float y = abs( x );
	float a = 0.8543985 + ( 0.4965155 + 0.0145206 * y ) * y;
	float b = 3.4175940 + ( 4.1616724 + y ) * y;
	float v = a / b;
	float theta_sintheta = ( x > 0.0 ) ? v : 0.5 * inversesqrt( max( 1.0 - x * x, 1e-7 ) ) - v;
	return cross( v1, v2 ) * theta_sintheta;
}
vec3 LTC_Evaluate( const in vec3 N, const in vec3 V, const in vec3 P, const in mat3 mInv, const in vec3 rectCoords[ 4 ] ) {
	vec3 v1 = rectCoords[ 1 ] - rectCoords[ 0 ];
	vec3 v2 = rectCoords[ 3 ] - rectCoords[ 0 ];
	vec3 lightNormal = cross( v1, v2 );
	if( dot( lightNormal, P - rectCoords[ 0 ] ) < 0.0 ) return vec3( 0.0 );
	vec3 T1, T2;
	T1 = normalize( V - N * dot( V, N ) );
	T2 = - cross( N, T1 );
	mat3 mat = mInv * transpose( mat3( T1, T2, N ) );
	vec3 coords[ 4 ];
	coords[ 0 ] = mat * ( rectCoords[ 0 ] - P );
	coords[ 1 ] = mat * ( rectCoords[ 1 ] - P );
	coords[ 2 ] = mat * ( rectCoords[ 2 ] - P );
	coords[ 3 ] = mat * ( rectCoords[ 3 ] - P );
	coords[ 0 ] = normalize( coords[ 0 ] );
	coords[ 1 ] = normalize( coords[ 1 ] );
	coords[ 2 ] = normalize( coords[ 2 ] );
	coords[ 3 ] = normalize( coords[ 3 ] );
	vec3 vectorFormFactor = vec3( 0.0 );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 0 ], coords[ 1 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 1 ], coords[ 2 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 2 ], coords[ 3 ] );
	vectorFormFactor += LTC_EdgeVectorFormFactor( coords[ 3 ], coords[ 0 ] );
	float result = LTC_ClippedSphereFormFactor( vectorFormFactor );
	return vec3( result );
}
#if defined( USE_SHEEN )
float D_Charlie( float roughness, float dotNH ) {
	float alpha = pow2( roughness );
	float invAlpha = 1.0 / alpha;
	float cos2h = dotNH * dotNH;
	float sin2h = max( 1.0 - cos2h, 0.0078125 );
	return ( 2.0 + invAlpha ) * pow( sin2h, invAlpha * 0.5 ) / ( 2.0 * PI );
}
float V_Neubelt( float dotNV, float dotNL ) {
	return saturate( 1.0 / ( 4.0 * ( dotNL + dotNV - dotNL * dotNV ) ) );
}
vec3 BRDF_Sheen( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, vec3 sheenColor, const in float sheenRoughness ) {
	vec3 halfDir = normalize( lightDir + viewDir );
	float dotNL = saturate( dot( normal, lightDir ) );
	float dotNV = saturate( dot( normal, viewDir ) );
	float dotNH = saturate( dot( normal, halfDir ) );
	float D = D_Charlie( sheenRoughness, dotNH );
	float V = V_Neubelt( dotNV, dotNL );
	return sheenColor * ( D * V );
}
#endif
float IBLSheenBRDF( const in vec3 normal, const in vec3 viewDir, const in float roughness ) {
	float dotNV = saturate( dot( normal, viewDir ) );
	float r2 = roughness * roughness;
	float rInv = 1.0 / ( roughness + 0.1 );
	float a = -1.9362 + 1.0678 * roughness + 0.4573 * r2 - 0.8469 * rInv;
	float b = -0.6014 + 0.5538 * roughness - 0.4670 * r2 - 0.1255 * rInv;
	float DG = exp( a * dotNV + b );
	return saturate( DG );
}
vec3 EnvironmentBRDF( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float roughness ) {
	float dotNV = saturate( dot( normal, viewDir ) );
	vec2 fab = texture2D( dfgLUT, vec2( roughness, dotNV ) ).rg;
	return specularColor * fab.x + specularF90 * fab.y;
}
#ifdef USE_IRIDESCENCE
void computeMultiscatteringIridescence( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float iridescence, const in vec3 iridescenceF0, const in float roughness, inout vec3 singleScatter, inout vec3 multiScatter ) {
#else
void computeMultiscattering( const in vec3 normal, const in vec3 viewDir, const in vec3 specularColor, const in float specularF90, const in float roughness, inout vec3 singleScatter, inout vec3 multiScatter ) {
#endif
	float dotNV = saturate( dot( normal, viewDir ) );
	vec2 fab = texture2D( dfgLUT, vec2( roughness, dotNV ) ).rg;
	#ifdef USE_IRIDESCENCE
		vec3 Fr = mix( specularColor, iridescenceF0, iridescence );
	#else
		vec3 Fr = specularColor;
	#endif
	vec3 FssEss = Fr * fab.x + specularF90 * fab.y;
	float Ess = fab.x + fab.y;
	float Ems = 1.0 - Ess;
	vec3 Favg = Fr + ( 1.0 - Fr ) * 0.047619;	vec3 Fms = FssEss * Favg / ( 1.0 - Ems * Favg );
	singleScatter += FssEss;
	multiScatter += Fms * Ems;
}
vec3 BRDF_GGX_Multiscatter( const in vec3 lightDir, const in vec3 viewDir, const in vec3 normal, const in PhysicalMaterial material ) {
	vec3 singleScatter = BRDF_GGX( lightDir, viewDir, normal, material );
	float dotNL = saturate( dot( normal, lightDir ) );
	float dotNV = saturate( dot( normal, viewDir ) );
	vec2 dfgV = texture2D( dfgLUT, vec2( material.roughness, dotNV ) ).rg;
	vec2 dfgL = texture2D( dfgLUT, vec2( material.roughness, dotNL ) ).rg;
	vec3 FssEss_V = material.specularColorBlended * dfgV.x + material.specularF90 * dfgV.y;
	vec3 FssEss_L = material.specularColorBlended * dfgL.x + material.specularF90 * dfgL.y;
	float Ess_V = dfgV.x + dfgV.y;
	float Ess_L = dfgL.x + dfgL.y;
	float Ems_V = 1.0 - Ess_V;
	float Ems_L = 1.0 - Ess_L;
	vec3 Favg = material.specularColorBlended + ( 1.0 - material.specularColorBlended ) * 0.047619;
	vec3 Fms = FssEss_V * FssEss_L * Favg / ( 1.0 - Ems_V * Ems_L * Favg + EPSILON );
	float compensationFactor = Ems_V * Ems_L;
	vec3 multiScatter = Fms * compensationFactor;
	return singleScatter + multiScatter;
}
#if NUM_RECT_AREA_LIGHTS > 0
	void RE_Direct_RectArea_Physical( const in RectAreaLight rectAreaLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
		vec3 normal = geometryNormal;
		vec3 viewDir = geometryViewDir;
		vec3 position = geometryPosition;
		vec3 lightPos = rectAreaLight.position;
		vec3 halfWidth = rectAreaLight.halfWidth;
		vec3 halfHeight = rectAreaLight.halfHeight;
		vec3 lightColor = rectAreaLight.color;
		float roughness = material.roughness;
		vec3 rectCoords[ 4 ];
		rectCoords[ 0 ] = lightPos + halfWidth - halfHeight;		rectCoords[ 1 ] = lightPos - halfWidth - halfHeight;
		rectCoords[ 2 ] = lightPos - halfWidth + halfHeight;
		rectCoords[ 3 ] = lightPos + halfWidth + halfHeight;
		vec2 uv = LTC_Uv( normal, viewDir, roughness );
		vec4 t1 = texture2D( ltc_1, uv );
		vec4 t2 = texture2D( ltc_2, uv );
		mat3 mInv = mat3(
			vec3( t1.x, 0, t1.y ),
			vec3(    0, 1,    0 ),
			vec3( t1.z, 0, t1.w )
		);
		vec3 fresnel = ( material.specularColorBlended * t2.x + ( material.specularF90 - material.specularColorBlended ) * t2.y );
		reflectedLight.directSpecular += lightColor * fresnel * LTC_Evaluate( normal, viewDir, position, mInv, rectCoords );
		reflectedLight.directDiffuse += lightColor * material.diffuseContribution * LTC_Evaluate( normal, viewDir, position, mat3( 1.0 ), rectCoords );
		#ifdef USE_CLEARCOAT
			vec3 Ncc = geometryClearcoatNormal;
			vec2 uvClearcoat = LTC_Uv( Ncc, viewDir, material.clearcoatRoughness );
			vec4 t1Clearcoat = texture2D( ltc_1, uvClearcoat );
			vec4 t2Clearcoat = texture2D( ltc_2, uvClearcoat );
			mat3 mInvClearcoat = mat3(
				vec3( t1Clearcoat.x, 0, t1Clearcoat.y ),
				vec3(             0, 1,             0 ),
				vec3( t1Clearcoat.z, 0, t1Clearcoat.w )
			);
			vec3 fresnelClearcoat = material.clearcoatF0 * t2Clearcoat.x + ( material.clearcoatF90 - material.clearcoatF0 ) * t2Clearcoat.y;
			clearcoatSpecularDirect += lightColor * fresnelClearcoat * LTC_Evaluate( Ncc, viewDir, position, mInvClearcoat, rectCoords );
		#endif
	}
#endif
void RE_Direct_Physical( const in IncidentLight directLight, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
	float dotNL = saturate( dot( geometryNormal, directLight.direction ) );
	vec3 irradiance = dotNL * directLight.color;
	#ifdef USE_CLEARCOAT
		float dotNLcc = saturate( dot( geometryClearcoatNormal, directLight.direction ) );
		vec3 ccIrradiance = dotNLcc * directLight.color;
		clearcoatSpecularDirect += ccIrradiance * BRDF_GGX_Clearcoat( directLight.direction, geometryViewDir, geometryClearcoatNormal, material );
	#endif
	#ifdef USE_SHEEN
 
 		sheenSpecularDirect += irradiance * BRDF_Sheen( directLight.direction, geometryViewDir, geometryNormal, material.sheenColor, material.sheenRoughness );
 
 		float sheenAlbedoV = IBLSheenBRDF( geometryNormal, geometryViewDir, material.sheenRoughness );
 		float sheenAlbedoL = IBLSheenBRDF( geometryNormal, directLight.direction, material.sheenRoughness );
 
 		float sheenEnergyComp = 1.0 - max3( material.sheenColor ) * max( sheenAlbedoV, sheenAlbedoL );
 
 		irradiance *= sheenEnergyComp;
 
 	#endif
	reflectedLight.directSpecular += irradiance * BRDF_GGX_Multiscatter( directLight.direction, geometryViewDir, geometryNormal, material );
	reflectedLight.directDiffuse += irradiance * BRDF_Lambert( material.diffuseContribution );
}
void RE_IndirectDiffuse_Physical( const in vec3 irradiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight ) {
	vec3 diffuse = irradiance * BRDF_Lambert( material.diffuseContribution );
	#ifdef USE_SHEEN
		float sheenAlbedo = IBLSheenBRDF( geometryNormal, geometryViewDir, material.sheenRoughness );
		float sheenEnergyComp = 1.0 - max3( material.sheenColor ) * sheenAlbedo;
		diffuse *= sheenEnergyComp;
	#endif
	reflectedLight.indirectDiffuse += diffuse;
}
void RE_IndirectSpecular_Physical( const in vec3 radiance, const in vec3 irradiance, const in vec3 clearcoatRadiance, const in vec3 geometryPosition, const in vec3 geometryNormal, const in vec3 geometryViewDir, const in vec3 geometryClearcoatNormal, const in PhysicalMaterial material, inout ReflectedLight reflectedLight) {
	#ifdef USE_CLEARCOAT
		clearcoatSpecularIndirect += clearcoatRadiance * EnvironmentBRDF( geometryClearcoatNormal, geometryViewDir, material.clearcoatF0, material.clearcoatF90, material.clearcoatRoughness );
	#endif
	#ifdef USE_SHEEN
		sheenSpecularIndirect += irradiance * material.sheenColor * IBLSheenBRDF( geometryNormal, geometryViewDir, material.sheenRoughness ) * RECIPROCAL_PI;
 	#endif
	vec3 singleScatteringDielectric = vec3( 0.0 );
	vec3 multiScatteringDielectric = vec3( 0.0 );
	vec3 singleScatteringMetallic = vec3( 0.0 );
	vec3 multiScatteringMetallic = vec3( 0.0 );
	#ifdef USE_IRIDESCENCE
		computeMultiscatteringIridescence( geometryNormal, geometryViewDir, material.specularColor, material.specularF90, material.iridescence, material.iridescenceFresnelDielectric, material.roughness, singleScatteringDielectric, multiScatteringDielectric );
		computeMultiscatteringIridescence( geometryNormal, geometryViewDir, material.diffuseColor, material.specularF90, material.iridescence, material.iridescenceFresnelMetallic, material.roughness, singleScatteringMetallic, multiScatteringMetallic );
	#else
		computeMultiscattering( geometryNormal, geometryViewDir, material.specularColor, material.specularF90, material.roughness, singleScatteringDielectric, multiScatteringDielectric );
		computeMultiscattering( geometryNormal, geometryViewDir, material.diffuseColor, material.specularF90, material.roughness, singleScatteringMetallic, multiScatteringMetallic );
	#endif
	vec3 singleScattering = mix( singleScatteringDielectric, singleScatteringMetallic, material.metalness );
	vec3 multiScattering = mix( multiScatteringDielectric, multiScatteringMetallic, material.metalness );
	vec3 totalScatteringDielectric = singleScatteringDielectric + multiScatteringDielectric;
	vec3 diffuse = material.diffuseContribution * ( 1.0 - totalScatteringDielectric );
	vec3 cosineWeightedIrradiance = irradiance * RECIPROCAL_PI;
	vec3 indirectSpecular = radiance * singleScattering;
	indirectSpecular += multiScattering * cosineWeightedIrradiance;
	vec3 indirectDiffuse = diffuse * cosineWeightedIrradiance;
	#ifdef USE_SHEEN
		float sheenAlbedo = IBLSheenBRDF( geometryNormal, geometryViewDir, material.sheenRoughness );
		float sheenEnergyComp = 1.0 - max3( material.sheenColor ) * sheenAlbedo;
		indirectSpecular *= sheenEnergyComp;
		indirectDiffuse *= sheenEnergyComp;
	#endif
	reflectedLight.indirectSpecular += indirectSpecular;
	reflectedLight.indirectDiffuse += indirectDiffuse;
}
#define RE_Direct				RE_Direct_Physical
#define RE_Direct_RectArea		RE_Direct_RectArea_Physical
#define RE_IndirectDiffuse		RE_IndirectDiffuse_Physical
#define RE_IndirectSpecular		RE_IndirectSpecular_Physical
float computeSpecularOcclusion( const in float dotNV, const in float ambientOcclusion, const in float roughness ) {
	return saturate( pow( dotNV + ambientOcclusion, exp2( - 16.0 * roughness - 1.0 ) ) - 1.0 + ambientOcclusion );
}`,Fh=`
vec3 geometryPosition = - vViewPosition;
vec3 geometryNormal = normal;
vec3 geometryViewDir = ( isOrthographic ) ? vec3( 0, 0, 1 ) : normalize( vViewPosition );
vec3 geometryClearcoatNormal = vec3( 0.0 );
#ifdef USE_CLEARCOAT
	geometryClearcoatNormal = clearcoatNormal;
#endif
#ifdef USE_IRIDESCENCE
	float dotNVi = saturate( dot( normal, geometryViewDir ) );
	if ( material.iridescenceThickness == 0.0 ) {
		material.iridescence = 0.0;
	} else {
		material.iridescence = saturate( material.iridescence );
	}
	if ( material.iridescence > 0.0 ) {
		material.iridescenceFresnelDielectric = evalIridescence( 1.0, material.iridescenceIOR, dotNVi, material.iridescenceThickness, material.specularColor );
		material.iridescenceFresnelMetallic = evalIridescence( 1.0, material.iridescenceIOR, dotNVi, material.iridescenceThickness, material.diffuseColor );
		material.iridescenceFresnel = mix( material.iridescenceFresnelDielectric, material.iridescenceFresnelMetallic, material.metalness );
		material.iridescenceF0 = Schlick_to_F0( material.iridescenceFresnel, 1.0, dotNVi );
	}
#endif
IncidentLight directLight;
#if ( NUM_POINT_LIGHTS > 0 ) && defined( RE_Direct )
	PointLight pointLight;
	#if defined( USE_SHADOWMAP ) && NUM_POINT_LIGHT_SHADOWS > 0
	PointLightShadow pointLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_POINT_LIGHTS; i ++ ) {
		pointLight = pointLights[ i ];
		getPointLightInfo( pointLight, geometryPosition, directLight );
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_POINT_LIGHT_SHADOWS ) && ( defined( SHADOWMAP_TYPE_PCF ) || defined( SHADOWMAP_TYPE_BASIC ) )
		pointLightShadow = pointLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getPointShadow( pointShadowMap[ i ], pointLightShadow.shadowMapSize, pointLightShadow.shadowIntensity, pointLightShadow.shadowBias, pointLightShadow.shadowRadius, vPointShadowCoord[ i ], pointLightShadow.shadowCameraNear, pointLightShadow.shadowCameraFar ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_SPOT_LIGHTS > 0 ) && defined( RE_Direct )
	SpotLight spotLight;
	vec4 spotColor;
	vec3 spotLightCoord;
	bool inSpotLightMap;
	#if defined( USE_SHADOWMAP ) && NUM_SPOT_LIGHT_SHADOWS > 0
	SpotLightShadow spotLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHTS; i ++ ) {
		spotLight = spotLights[ i ];
		getSpotLightInfo( spotLight, geometryPosition, directLight );
		#if ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS )
		#define SPOT_LIGHT_MAP_INDEX UNROLLED_LOOP_INDEX
		#elif ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
		#define SPOT_LIGHT_MAP_INDEX NUM_SPOT_LIGHT_MAPS
		#else
		#define SPOT_LIGHT_MAP_INDEX ( UNROLLED_LOOP_INDEX - NUM_SPOT_LIGHT_SHADOWS + NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS )
		#endif
		#if ( SPOT_LIGHT_MAP_INDEX < NUM_SPOT_LIGHT_MAPS )
			spotLightCoord = vSpotLightCoord[ i ].xyz / vSpotLightCoord[ i ].w;
			inSpotLightMap = all( lessThan( abs( spotLightCoord * 2. - 1. ), vec3( 1.0 ) ) );
			spotColor = texture2D( spotLightMap[ SPOT_LIGHT_MAP_INDEX ], spotLightCoord.xy );
			directLight.color = inSpotLightMap ? directLight.color * spotColor.rgb : directLight.color;
		#endif
		#undef SPOT_LIGHT_MAP_INDEX
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
		spotLightShadow = spotLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getShadow( spotShadowMap[ i ], spotLightShadow.shadowMapSize, spotLightShadow.shadowIntensity, spotLightShadow.shadowBias, spotLightShadow.shadowRadius, vSpotLightCoord[ i ] ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_DIR_LIGHTS > 0 ) && defined( RE_Direct )
	DirectionalLight directionalLight;
	#if defined( USE_SHADOWMAP ) && NUM_DIR_LIGHT_SHADOWS > 0
	DirectionalLightShadow directionalLightShadow;
	#endif
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_DIR_LIGHTS; i ++ ) {
		directionalLight = directionalLights[ i ];
		getDirectionalLightInfo( directionalLight, directLight );
		#if defined( USE_SHADOWMAP ) && ( UNROLLED_LOOP_INDEX < NUM_DIR_LIGHT_SHADOWS )
		directionalLightShadow = directionalLightShadows[ i ];
		directLight.color *= ( directLight.visible && receiveShadow ) ? getShadow( directionalShadowMap[ i ], directionalLightShadow.shadowMapSize, directionalLightShadow.shadowIntensity, directionalLightShadow.shadowBias, directionalLightShadow.shadowRadius, vDirectionalShadowCoord[ i ] ) : 1.0;
		#endif
		RE_Direct( directLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if ( NUM_RECT_AREA_LIGHTS > 0 ) && defined( RE_Direct_RectArea )
	RectAreaLight rectAreaLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_RECT_AREA_LIGHTS; i ++ ) {
		rectAreaLight = rectAreaLights[ i ];
		RE_Direct_RectArea( rectAreaLight, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
	}
	#pragma unroll_loop_end
#endif
#if defined( RE_IndirectDiffuse )
	vec3 iblIrradiance = vec3( 0.0 );
	vec3 irradiance = getAmbientLightIrradiance( ambientLightColor );
	#if defined( USE_LIGHT_PROBES )
		irradiance += getLightProbeIrradiance( lightProbe, geometryNormal );
	#endif
	#if ( NUM_HEMI_LIGHTS > 0 )
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_HEMI_LIGHTS; i ++ ) {
			irradiance += getHemisphereLightIrradiance( hemisphereLights[ i ], geometryNormal );
		}
		#pragma unroll_loop_end
	#endif
	#ifdef USE_LIGHT_PROBES_GRID
		vec3 probeWorldPos = ( ( vec4( geometryPosition, 1.0 ) - viewMatrix[ 3 ] ) * viewMatrix ).xyz;
		vec3 probeWorldNormal = transformNormalByInverseViewMatrix( geometryNormal, viewMatrix );
		irradiance += getLightProbeGridIrradiance( probeWorldPos, probeWorldNormal );
	#endif
#endif
#if defined( RE_IndirectSpecular )
	vec3 radiance = vec3( 0.0 );
	vec3 clearcoatRadiance = vec3( 0.0 );
#endif`,Oh=`#if defined( RE_IndirectDiffuse )
	#ifdef USE_LIGHTMAP
		vec4 lightMapTexel = texture2D( lightMap, vLightMapUv );
		vec3 lightMapIrradiance = lightMapTexel.rgb * lightMapIntensity;
		irradiance += lightMapIrradiance;
	#endif
	#if defined( USE_ENVMAP ) && defined( ENVMAP_TYPE_CUBE_UV )
		#if defined( STANDARD ) || defined( LAMBERT ) || defined( PHONG )
			iblIrradiance += getIBLIrradiance( geometryNormal );
		#endif
	#endif
#endif
#if defined( USE_ENVMAP ) && defined( RE_IndirectSpecular )
	#ifdef USE_ANISOTROPY
		radiance += getIBLAnisotropyRadiance( geometryViewDir, geometryNormal, material.roughness, material.anisotropyB, material.anisotropy );
	#else
		radiance += getIBLRadiance( geometryViewDir, geometryNormal, material.roughness );
	#endif
	#ifdef USE_CLEARCOAT
		clearcoatRadiance += getIBLRadiance( geometryViewDir, geometryClearcoatNormal, material.clearcoatRoughness );
	#endif
#endif`,Bh=`#if defined( RE_IndirectDiffuse )
	#if defined( LAMBERT ) || defined( PHONG )
		irradiance += iblIrradiance;
	#endif
	RE_IndirectDiffuse( irradiance, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
#endif
#if defined( RE_IndirectSpecular )
	RE_IndirectSpecular( radiance, iblIrradiance, clearcoatRadiance, geometryPosition, geometryNormal, geometryViewDir, geometryClearcoatNormal, material, reflectedLight );
#endif`,zh=`#ifdef USE_LIGHT_PROBES_GRID
uniform highp sampler3D probesSH;
uniform vec3 probesMin;
uniform vec3 probesMax;
uniform vec3 probesResolution;
vec3 getLightProbeGridIrradiance( vec3 worldPos, vec3 worldNormal ) {
	vec3 res = probesResolution;
	vec3 gridRange = probesMax - probesMin;
	vec3 resMinusOne = res - 1.0;
	vec3 probeSpacing = gridRange / resMinusOne;
	vec3 samplePos = worldPos + worldNormal * probeSpacing * 0.5;
	vec3 uvw = clamp( ( samplePos - probesMin ) / gridRange, 0.0, 1.0 );
	uvw = uvw * resMinusOne / res + 0.5 / res;
	float nz          = res.z;
	float paddedSlices = nz + 2.0;
	float atlasDepth  = 7.0 * paddedSlices;
	float uvZBase     = uvw.z * nz + 1.0;
	vec4 s0 = texture( probesSH, vec3( uvw.xy, ( uvZBase                       ) / atlasDepth ) );
	vec4 s1 = texture( probesSH, vec3( uvw.xy, ( uvZBase +       paddedSlices   ) / atlasDepth ) );
	vec4 s2 = texture( probesSH, vec3( uvw.xy, ( uvZBase + 2.0 * paddedSlices   ) / atlasDepth ) );
	vec4 s3 = texture( probesSH, vec3( uvw.xy, ( uvZBase + 3.0 * paddedSlices   ) / atlasDepth ) );
	vec4 s4 = texture( probesSH, vec3( uvw.xy, ( uvZBase + 4.0 * paddedSlices   ) / atlasDepth ) );
	vec4 s5 = texture( probesSH, vec3( uvw.xy, ( uvZBase + 5.0 * paddedSlices   ) / atlasDepth ) );
	vec4 s6 = texture( probesSH, vec3( uvw.xy, ( uvZBase + 6.0 * paddedSlices   ) / atlasDepth ) );
	vec3 c0 = s0.xyz;
	vec3 c1 = vec3( s0.w, s1.xy );
	vec3 c2 = vec3( s1.zw, s2.x );
	vec3 c3 = s2.yzw;
	vec3 c4 = s3.xyz;
	vec3 c5 = vec3( s3.w, s4.xy );
	vec3 c6 = vec3( s4.zw, s5.x );
	vec3 c7 = s5.yzw;
	vec3 c8 = s6.xyz;
	float x = worldNormal.x, y = worldNormal.y, z = worldNormal.z;
	vec3 result = c0 * 0.886227;
	result += c1 * 2.0 * 0.511664 * y;
	result += c2 * 2.0 * 0.511664 * z;
	result += c3 * 2.0 * 0.511664 * x;
	result += c4 * 2.0 * 0.429043 * x * y;
	result += c5 * 2.0 * 0.429043 * y * z;
	result += c6 * ( 0.743125 * z * z - 0.247708 );
	result += c7 * 2.0 * 0.429043 * x * z;
	result += c8 * 0.429043 * ( x * x - y * y );
	return max( result, vec3( 0.0 ) );
}
#endif`,Vh=`#if defined( USE_LOGARITHMIC_DEPTH_BUFFER )
	gl_FragDepth = vIsPerspective == 0.0 ? gl_FragCoord.z : log2( vFragDepth ) * logDepthBufFC * 0.5;
#endif`,kh=`#if defined( USE_LOGARITHMIC_DEPTH_BUFFER )
	uniform float logDepthBufFC;
	varying float vFragDepth;
	varying float vIsPerspective;
#endif`,Gh=`#ifdef USE_LOGARITHMIC_DEPTH_BUFFER
	varying float vFragDepth;
	varying float vIsPerspective;
#endif`,Hh=`#ifdef USE_LOGARITHMIC_DEPTH_BUFFER
	vFragDepth = 1.0 + gl_Position.w;
	vIsPerspective = float( isPerspectiveMatrix( projectionMatrix ) );
#endif`,Wh=`#ifdef USE_MAP
	vec4 sampledDiffuseColor = texture2D( map, vMapUv );
	#ifdef DECODE_VIDEO_TEXTURE
		sampledDiffuseColor = sRGBTransferEOTF( sampledDiffuseColor );
	#endif
	diffuseColor *= sampledDiffuseColor;
#endif`,Xh=`#ifdef USE_MAP
	uniform sampler2D map;
#endif`,qh=`#if defined( USE_MAP ) || defined( USE_ALPHAMAP )
	#if defined( USE_POINTS_UV )
		vec2 uv = vUv;
	#else
		vec2 uv = ( uvTransform * vec3( gl_PointCoord.x, 1.0 - gl_PointCoord.y, 1 ) ).xy;
	#endif
#endif
#ifdef USE_MAP
	diffuseColor *= texture2D( map, uv );
#endif
#ifdef USE_ALPHAMAP
	diffuseColor.a *= texture2D( alphaMap, uv ).g;
#endif`,Yh=`#if defined( USE_POINTS_UV )
	varying vec2 vUv;
#else
	#if defined( USE_MAP ) || defined( USE_ALPHAMAP )
		uniform mat3 uvTransform;
	#endif
#endif
#ifdef USE_MAP
	uniform sampler2D map;
#endif
#ifdef USE_ALPHAMAP
	uniform sampler2D alphaMap;
#endif`,Zh=`float metalnessFactor = metalness;
#ifdef USE_METALNESSMAP
	vec4 texelMetalness = texture2D( metalnessMap, vMetalnessMapUv );
	metalnessFactor *= texelMetalness.b;
#endif`,Jh=`#ifdef USE_METALNESSMAP
	uniform sampler2D metalnessMap;
#endif`,$h=`#ifdef USE_INSTANCING_MORPH
	float morphTargetInfluences[ MORPHTARGETS_COUNT ];
	float morphTargetBaseInfluence = texelFetch( morphTexture, ivec2( 0, gl_InstanceID ), 0 ).r;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		morphTargetInfluences[i] =  texelFetch( morphTexture, ivec2( i + 1, gl_InstanceID ), 0 ).r;
	}
#endif`,Kh=`#if defined( USE_MORPHCOLORS )
	vColor *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		#if defined( USE_COLOR_ALPHA )
			if ( morphTargetInfluences[ i ] != 0.0 ) vColor += getMorph( gl_VertexID, i, 2 ) * morphTargetInfluences[ i ];
		#elif defined( USE_COLOR )
			if ( morphTargetInfluences[ i ] != 0.0 ) vColor += getMorph( gl_VertexID, i, 2 ).rgb * morphTargetInfluences[ i ];
		#endif
	}
#endif`,Qh=`#ifdef USE_MORPHNORMALS
	objectNormal *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		if ( morphTargetInfluences[ i ] != 0.0 ) objectNormal += getMorph( gl_VertexID, i, 1 ).xyz * morphTargetInfluences[ i ];
	}
#endif`,jh=`#ifdef USE_MORPHTARGETS
	#ifndef USE_INSTANCING_MORPH
		uniform float morphTargetBaseInfluence;
		uniform float morphTargetInfluences[ MORPHTARGETS_COUNT ];
	#endif
	uniform sampler2DArray morphTargetsTexture;
	uniform ivec2 morphTargetsTextureSize;
	vec4 getMorph( const in int vertexIndex, const in int morphTargetIndex, const in int offset ) {
		int texelIndex = vertexIndex * MORPHTARGETS_TEXTURE_STRIDE + offset;
		int y = texelIndex / morphTargetsTextureSize.x;
		int x = texelIndex - y * morphTargetsTextureSize.x;
		ivec3 morphUV = ivec3( x, y, morphTargetIndex );
		return texelFetch( morphTargetsTexture, morphUV, 0 );
	}
#endif`,eu=`#ifdef USE_MORPHTARGETS
	transformed *= morphTargetBaseInfluence;
	for ( int i = 0; i < MORPHTARGETS_COUNT; i ++ ) {
		if ( morphTargetInfluences[ i ] != 0.0 ) transformed += getMorph( gl_VertexID, i, 0 ).xyz * morphTargetInfluences[ i ];
	}
#endif`,tu=`float faceDirection = gl_FrontFacing ? 1.0 : - 1.0;
#ifdef FLAT_SHADED
	vec3 fdx = dFdx( vViewPosition );
	vec3 fdy = dFdy( vViewPosition );
	vec3 normal = normalize( cross( fdx, fdy ) );
#else
	vec3 normal = normalize( vNormal );
	#ifdef DOUBLE_SIDED
		normal *= faceDirection;
	#endif
#endif
#if defined( USE_NORMALMAP_TANGENTSPACE ) || defined( USE_CLEARCOAT_NORMALMAP ) || defined( USE_ANISOTROPY )
	#ifdef USE_TANGENT
		mat3 tbn = mat3( normalize( vTangent ), normalize( vBitangent ), normal );
	#else
		mat3 tbn = getTangentFrame( - vViewPosition, normal,
		#if defined( USE_NORMALMAP )
			vNormalMapUv
		#elif defined( USE_CLEARCOAT_NORMALMAP )
			vClearcoatNormalMapUv
		#else
			vUv
		#endif
		);
	#endif
	#ifdef DOUBLE_SIDED
		tbn[0] *= faceDirection;
		tbn[1] *= faceDirection;
	#endif
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	#ifdef USE_TANGENT
		mat3 tbn2 = mat3( normalize( vTangent ), normalize( vBitangent ), normal );
	#else
		mat3 tbn2 = getTangentFrame( - vViewPosition, normal, vClearcoatNormalMapUv );
	#endif
	#ifdef DOUBLE_SIDED
		tbn2[0] *= faceDirection;
		tbn2[1] *= faceDirection;
	#endif
#endif
vec3 nonPerturbedNormal = normal;`,nu=`#ifdef USE_NORMALMAP_OBJECTSPACE
	normal = texture2D( normalMap, vNormalMapUv ).xyz * 2.0 - 1.0;
	#ifdef FLIP_SIDED
		normal = - normal;
	#endif
	#ifdef DOUBLE_SIDED
		normal = normal * faceDirection;
	#endif
	normal = normalize( normalMatrix * normal );
#elif defined( USE_NORMALMAP_TANGENTSPACE )
	vec3 mapN = texture2D( normalMap, vNormalMapUv ).xyz * 2.0 - 1.0;
	#if defined( USE_PACKED_NORMALMAP )
		mapN = vec3( mapN.xy, sqrt( saturate( 1.0 - dot( mapN.xy, mapN.xy ) ) ) );
	#endif
	mapN.xy *= normalScale;
	normal = normalize( tbn * mapN );
#elif defined( USE_BUMPMAP )
	normal = perturbNormalArb( - vViewPosition, normal, dHdxy_fwd(), faceDirection );
#endif`,iu=`#ifndef FLAT_SHADED
	varying vec3 vNormal;
	#ifdef USE_TANGENT
		varying vec3 vTangent;
		varying vec3 vBitangent;
	#endif
#endif`,su=`#ifndef FLAT_SHADED
	varying vec3 vNormal;
	#ifdef USE_TANGENT
		varying vec3 vTangent;
		varying vec3 vBitangent;
	#endif
#endif`,ru=`#ifndef FLAT_SHADED
	vNormal = normalize( transformedNormal );
	#ifdef USE_TANGENT
		vTangent = normalize( transformedTangent );
		vBitangent = normalize( cross( vNormal, vTangent ) * tangent.w );
		#ifdef FLIP_SIDED
			vBitangent = - vBitangent;
		#endif
	#endif
#endif`,au=`#ifdef USE_NORMALMAP
	uniform sampler2D normalMap;
	uniform vec2 normalScale;
#endif
#ifdef USE_NORMALMAP_OBJECTSPACE
	uniform mat3 normalMatrix;
#endif
#if ! defined ( USE_TANGENT ) && ( defined ( USE_NORMALMAP_TANGENTSPACE ) || defined ( USE_CLEARCOAT_NORMALMAP ) || defined( USE_ANISOTROPY ) )
	mat3 getTangentFrame( vec3 eye_pos, vec3 surf_norm, vec2 uv ) {
		vec3 q0 = dFdx( eye_pos.xyz );
		vec3 q1 = dFdy( eye_pos.xyz );
		vec2 st0 = dFdx( uv.st );
		vec2 st1 = dFdy( uv.st );
		vec3 N = surf_norm;
		vec3 q1perp = cross( q1, N );
		vec3 q0perp = cross( N, q0 );
		vec3 T = q1perp * st0.x + q0perp * st1.x;
		vec3 B = q1perp * st0.y + q0perp * st1.y;
		float det = max( dot( T, T ), dot( B, B ) );
		float scale = ( det == 0.0 ) ? 0.0 : inversesqrt( det );
		return mat3( T * scale, B * scale, N );
	}
#endif`,ou=`#ifdef USE_CLEARCOAT
	vec3 clearcoatNormal = nonPerturbedNormal;
#endif`,lu=`#ifdef USE_CLEARCOAT_NORMALMAP
	vec3 clearcoatMapN = texture2D( clearcoatNormalMap, vClearcoatNormalMapUv ).xyz * 2.0 - 1.0;
	clearcoatMapN.xy *= clearcoatNormalScale;
	clearcoatNormal = normalize( tbn2 * clearcoatMapN );
#endif`,cu=`#ifdef USE_CLEARCOATMAP
	uniform sampler2D clearcoatMap;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	uniform sampler2D clearcoatNormalMap;
	uniform vec2 clearcoatNormalScale;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	uniform sampler2D clearcoatRoughnessMap;
#endif`,hu=`#ifdef USE_IRIDESCENCEMAP
	uniform sampler2D iridescenceMap;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	uniform sampler2D iridescenceThicknessMap;
#endif`,uu=`#ifdef OPAQUE
diffuseColor.a = 1.0;
#endif
#ifdef USE_TRANSMISSION
diffuseColor.a *= material.transmissionAlpha;
#endif
gl_FragColor = vec4( outgoingLight, diffuseColor.a );`,du=`vec3 packNormalToRGB( const in vec3 normal ) {
	return normalize( normal ) * 0.5 + 0.5;
}
vec3 unpackRGBToNormal( const in vec3 rgb ) {
	return 2.0 * rgb.xyz - 1.0;
}
const float PackUpscale = 256. / 255.;const float UnpackDownscale = 255. / 256.;const float ShiftRight8 = 1. / 256.;
const float Inv255 = 1. / 255.;
const vec4 PackFactors = vec4( 1.0, 256.0, 256.0 * 256.0, 256.0 * 256.0 * 256.0 );
const vec2 UnpackFactors2 = vec2( UnpackDownscale, 1.0 / PackFactors.g );
const vec3 UnpackFactors3 = vec3( UnpackDownscale / PackFactors.rg, 1.0 / PackFactors.b );
const vec4 UnpackFactors4 = vec4( UnpackDownscale / PackFactors.rgb, 1.0 / PackFactors.a );
vec4 packDepthToRGBA( const in float v ) {
	if( v <= 0.0 )
		return vec4( 0., 0., 0., 0. );
	if( v >= 1.0 )
		return vec4( 1., 1., 1., 1. );
	float vuf;
	float af = modf( v * PackFactors.a, vuf );
	float bf = modf( vuf * ShiftRight8, vuf );
	float gf = modf( vuf * ShiftRight8, vuf );
	return vec4( vuf * Inv255, gf * PackUpscale, bf * PackUpscale, af );
}
vec3 packDepthToRGB( const in float v ) {
	if( v <= 0.0 )
		return vec3( 0., 0., 0. );
	if( v >= 1.0 )
		return vec3( 1., 1., 1. );
	float vuf;
	float bf = modf( v * PackFactors.b, vuf );
	float gf = modf( vuf * ShiftRight8, vuf );
	return vec3( vuf * Inv255, gf * PackUpscale, bf );
}
vec2 packDepthToRG( const in float v ) {
	if( v <= 0.0 )
		return vec2( 0., 0. );
	if( v >= 1.0 )
		return vec2( 1., 1. );
	float vuf;
	float gf = modf( v * 256., vuf );
	return vec2( vuf * Inv255, gf );
}
float unpackRGBAToDepth( const in vec4 v ) {
	return dot( v, UnpackFactors4 );
}
float unpackRGBToDepth( const in vec3 v ) {
	return dot( v, UnpackFactors3 );
}
float unpackRGToDepth( const in vec2 v ) {
	return v.r * UnpackFactors2.r + v.g * UnpackFactors2.g;
}
vec4 pack2HalfToRGBA( const in vec2 v ) {
	vec4 r = vec4( v.x, fract( v.x * 255.0 ), v.y, fract( v.y * 255.0 ) );
	return vec4( r.x - r.y / 255.0, r.y, r.z - r.w / 255.0, r.w );
}
vec2 unpackRGBATo2Half( const in vec4 v ) {
	return vec2( v.x + ( v.y / 255.0 ), v.z + ( v.w / 255.0 ) );
}
float viewZToOrthographicDepth( const in float viewZ, const in float near, const in float far ) {
	return ( viewZ + near ) / ( near - far );
}
float orthographicDepthToViewZ( const in float depth, const in float near, const in float far ) {
	#ifdef USE_REVERSED_DEPTH_BUFFER
	
		return depth * ( far - near ) - far;
	#else
		return depth * ( near - far ) - near;
	#endif
}
float viewZToPerspectiveDepth( const in float viewZ, const in float near, const in float far ) {
	return ( ( near + viewZ ) * far ) / ( ( far - near ) * viewZ );
}
float perspectiveDepthToViewZ( const in float depth, const in float near, const in float far ) {
	
	#ifdef USE_REVERSED_DEPTH_BUFFER
		return ( near * far ) / ( ( near - far ) * depth - near );
	#else
		return ( near * far ) / ( ( far - near ) * depth - far );
	#endif
}`,fu=`#ifdef PREMULTIPLIED_ALPHA
	gl_FragColor.rgb *= gl_FragColor.a;
#endif`,pu=`vec4 mvPosition = vec4( transformed, 1.0 );
#ifdef USE_BATCHING
	mvPosition = batchingMatrix * mvPosition;
#endif
#ifdef USE_INSTANCING
	mvPosition = instanceMatrix * mvPosition;
#endif
mvPosition = modelViewMatrix * mvPosition;
gl_Position = projectionMatrix * mvPosition;`,mu=`#ifdef DITHERING
	gl_FragColor.rgb = dithering( gl_FragColor.rgb );
#endif`,gu=`#ifdef DITHERING
	vec3 dithering( vec3 color ) {
		float grid_position = rand( gl_FragCoord.xy );
		vec3 dither_shift_RGB = vec3( 0.25 / 255.0, -0.25 / 255.0, 0.25 / 255.0 );
		dither_shift_RGB = mix( 2.0 * dither_shift_RGB, -2.0 * dither_shift_RGB, grid_position );
		return color + dither_shift_RGB;
	}
#endif`,_u=`float roughnessFactor = roughness;
#ifdef USE_ROUGHNESSMAP
	vec4 texelRoughness = texture2D( roughnessMap, vRoughnessMapUv );
	roughnessFactor *= texelRoughness.g;
#endif`,xu=`#ifdef USE_ROUGHNESSMAP
	uniform sampler2D roughnessMap;
#endif`,vu=`#if NUM_SPOT_LIGHT_COORDS > 0
	varying vec4 vSpotLightCoord[ NUM_SPOT_LIGHT_COORDS ];
#endif
#if NUM_SPOT_LIGHT_MAPS > 0
	uniform sampler2D spotLightMap[ NUM_SPOT_LIGHT_MAPS ];
#endif
#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
		#if defined( SHADOWMAP_TYPE_PCF )
			uniform sampler2DShadow directionalShadowMap[ NUM_DIR_LIGHT_SHADOWS ];
		#else
			uniform sampler2D directionalShadowMap[ NUM_DIR_LIGHT_SHADOWS ];
		#endif
		varying vec4 vDirectionalShadowCoord[ NUM_DIR_LIGHT_SHADOWS ];
		struct DirectionalLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform DirectionalLightShadow directionalLightShadows[ NUM_DIR_LIGHT_SHADOWS ];
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
		#if defined( SHADOWMAP_TYPE_PCF )
			uniform sampler2DShadow spotShadowMap[ NUM_SPOT_LIGHT_SHADOWS ];
		#else
			uniform sampler2D spotShadowMap[ NUM_SPOT_LIGHT_SHADOWS ];
		#endif
		struct SpotLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform SpotLightShadow spotLightShadows[ NUM_SPOT_LIGHT_SHADOWS ];
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		#if defined( SHADOWMAP_TYPE_PCF )
			uniform samplerCubeShadow pointShadowMap[ NUM_POINT_LIGHT_SHADOWS ];
		#elif defined( SHADOWMAP_TYPE_BASIC )
			uniform samplerCube pointShadowMap[ NUM_POINT_LIGHT_SHADOWS ];
		#endif
		varying vec4 vPointShadowCoord[ NUM_POINT_LIGHT_SHADOWS ];
		struct PointLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
			float shadowCameraNear;
			float shadowCameraFar;
		};
		uniform PointLightShadow pointLightShadows[ NUM_POINT_LIGHT_SHADOWS ];
	#endif
	#if defined( SHADOWMAP_TYPE_PCF )
		float interleavedGradientNoise( vec2 position ) {
			return fract( 52.9829189 * fract( dot( position, vec2( 0.06711056, 0.00583715 ) ) ) );
		}
		vec2 vogelDiskSample( int sampleIndex, int samplesCount, float phi ) {
			const float goldenAngle = 2.399963229728653;
			float r = sqrt( ( float( sampleIndex ) + 0.5 ) / float( samplesCount ) );
			float theta = float( sampleIndex ) * goldenAngle + phi;
			return vec2( cos( theta ), sin( theta ) ) * r;
		}
	#endif
	#if defined( SHADOWMAP_TYPE_PCF )
		float getShadow( sampler2DShadow shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord ) {
			float shadow = 1.0;
			shadowCoord.xyz /= shadowCoord.w;
			shadowCoord.z += shadowBias;
			bool inFrustum = shadowCoord.x >= 0.0 && shadowCoord.x <= 1.0 && shadowCoord.y >= 0.0 && shadowCoord.y <= 1.0;
			bool frustumTest = inFrustum && shadowCoord.z <= 1.0;
			if ( frustumTest ) {
				vec2 texelSize = vec2( 1.0 ) / shadowMapSize;
				float radius = shadowRadius * texelSize.x;
				float phi = interleavedGradientNoise( gl_FragCoord.xy ) * PI2;
				shadow = (
					texture( shadowMap, vec3( shadowCoord.xy + vogelDiskSample( 0, 5, phi ) * radius, shadowCoord.z ) ) +
					texture( shadowMap, vec3( shadowCoord.xy + vogelDiskSample( 1, 5, phi ) * radius, shadowCoord.z ) ) +
					texture( shadowMap, vec3( shadowCoord.xy + vogelDiskSample( 2, 5, phi ) * radius, shadowCoord.z ) ) +
					texture( shadowMap, vec3( shadowCoord.xy + vogelDiskSample( 3, 5, phi ) * radius, shadowCoord.z ) ) +
					texture( shadowMap, vec3( shadowCoord.xy + vogelDiskSample( 4, 5, phi ) * radius, shadowCoord.z ) )
				) * 0.2;
			}
			return mix( 1.0, shadow, shadowIntensity );
		}
	#elif defined( SHADOWMAP_TYPE_VSM )
		float getShadow( sampler2D shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord ) {
			float shadow = 1.0;
			shadowCoord.xyz /= shadowCoord.w;
			#ifdef USE_REVERSED_DEPTH_BUFFER
				shadowCoord.z -= shadowBias;
			#else
				shadowCoord.z += shadowBias;
			#endif
			bool inFrustum = shadowCoord.x >= 0.0 && shadowCoord.x <= 1.0 && shadowCoord.y >= 0.0 && shadowCoord.y <= 1.0;
			bool frustumTest = inFrustum && shadowCoord.z <= 1.0;
			if ( frustumTest ) {
				vec2 distribution = texture2D( shadowMap, shadowCoord.xy ).rg;
				float mean = distribution.x;
				float variance = distribution.y * distribution.y;
				#ifdef USE_REVERSED_DEPTH_BUFFER
					float hard_shadow = step( mean, shadowCoord.z );
				#else
					float hard_shadow = step( shadowCoord.z, mean );
				#endif
				
				if ( hard_shadow == 1.0 ) {
					shadow = 1.0;
				} else {
					variance = max( variance, 0.0000001 );
					float d = shadowCoord.z - mean;
					float p_max = variance / ( variance + d * d );
					p_max = clamp( ( p_max - 0.3 ) / 0.65, 0.0, 1.0 );
					shadow = max( hard_shadow, p_max );
				}
			}
			return mix( 1.0, shadow, shadowIntensity );
		}
	#else
		float getShadow( sampler2D shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord ) {
			float shadow = 1.0;
			shadowCoord.xyz /= shadowCoord.w;
			#ifdef USE_REVERSED_DEPTH_BUFFER
				shadowCoord.z -= shadowBias;
			#else
				shadowCoord.z += shadowBias;
			#endif
			bool inFrustum = shadowCoord.x >= 0.0 && shadowCoord.x <= 1.0 && shadowCoord.y >= 0.0 && shadowCoord.y <= 1.0;
			bool frustumTest = inFrustum && shadowCoord.z <= 1.0;
			if ( frustumTest ) {
				float depth = texture2D( shadowMap, shadowCoord.xy ).r;
				#ifdef USE_REVERSED_DEPTH_BUFFER
					shadow = step( depth, shadowCoord.z );
				#else
					shadow = step( shadowCoord.z, depth );
				#endif
			}
			return mix( 1.0, shadow, shadowIntensity );
		}
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
	#if defined( SHADOWMAP_TYPE_PCF )
	float getPointShadow( samplerCubeShadow shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord, float shadowCameraNear, float shadowCameraFar ) {
		float shadow = 1.0;
		vec3 lightToPosition = shadowCoord.xyz;
		vec3 bd3D = normalize( lightToPosition );
		vec3 absVec = abs( lightToPosition );
		float viewSpaceZ = max( max( absVec.x, absVec.y ), absVec.z );
		if ( viewSpaceZ - shadowCameraFar <= 0.0 && viewSpaceZ - shadowCameraNear >= 0.0 ) {
			#ifdef USE_REVERSED_DEPTH_BUFFER
				float dp = ( shadowCameraNear * ( shadowCameraFar - viewSpaceZ ) ) / ( viewSpaceZ * ( shadowCameraFar - shadowCameraNear ) );
				dp -= shadowBias;
			#else
				float dp = ( shadowCameraFar * ( viewSpaceZ - shadowCameraNear ) ) / ( viewSpaceZ * ( shadowCameraFar - shadowCameraNear ) );
				dp += shadowBias;
			#endif
			float texelSize = shadowRadius / shadowMapSize.x;
			vec3 absDir = abs( bd3D );
			vec3 tangent = absDir.x > absDir.z ? vec3( 0.0, 1.0, 0.0 ) : vec3( 1.0, 0.0, 0.0 );
			tangent = normalize( cross( bd3D, tangent ) );
			vec3 bitangent = cross( bd3D, tangent );
			float phi = interleavedGradientNoise( gl_FragCoord.xy ) * PI2;
			vec2 sample0 = vogelDiskSample( 0, 5, phi );
			vec2 sample1 = vogelDiskSample( 1, 5, phi );
			vec2 sample2 = vogelDiskSample( 2, 5, phi );
			vec2 sample3 = vogelDiskSample( 3, 5, phi );
			vec2 sample4 = vogelDiskSample( 4, 5, phi );
			shadow = (
				texture( shadowMap, vec4( bd3D + ( tangent * sample0.x + bitangent * sample0.y ) * texelSize, dp ) ) +
				texture( shadowMap, vec4( bd3D + ( tangent * sample1.x + bitangent * sample1.y ) * texelSize, dp ) ) +
				texture( shadowMap, vec4( bd3D + ( tangent * sample2.x + bitangent * sample2.y ) * texelSize, dp ) ) +
				texture( shadowMap, vec4( bd3D + ( tangent * sample3.x + bitangent * sample3.y ) * texelSize, dp ) ) +
				texture( shadowMap, vec4( bd3D + ( tangent * sample4.x + bitangent * sample4.y ) * texelSize, dp ) )
			) * 0.2;
		}
		return mix( 1.0, shadow, shadowIntensity );
	}
	#elif defined( SHADOWMAP_TYPE_BASIC )
	float getPointShadow( samplerCube shadowMap, vec2 shadowMapSize, float shadowIntensity, float shadowBias, float shadowRadius, vec4 shadowCoord, float shadowCameraNear, float shadowCameraFar ) {
		float shadow = 1.0;
		vec3 lightToPosition = shadowCoord.xyz;
		vec3 absVec = abs( lightToPosition );
		float viewSpaceZ = max( max( absVec.x, absVec.y ), absVec.z );
		if ( viewSpaceZ - shadowCameraFar <= 0.0 && viewSpaceZ - shadowCameraNear >= 0.0 ) {
			float dp = ( shadowCameraFar * ( viewSpaceZ - shadowCameraNear ) ) / ( viewSpaceZ * ( shadowCameraFar - shadowCameraNear ) );
			dp += shadowBias;
			vec3 bd3D = normalize( lightToPosition );
			float depth = textureCube( shadowMap, bd3D ).r;
			#ifdef USE_REVERSED_DEPTH_BUFFER
				depth = 1.0 - depth;
			#endif
			shadow = step( dp, depth );
		}
		return mix( 1.0, shadow, shadowIntensity );
	}
	#endif
	#endif
#endif`,yu=`#if NUM_SPOT_LIGHT_COORDS > 0
	uniform mat4 spotLightMatrix[ NUM_SPOT_LIGHT_COORDS ];
	varying vec4 vSpotLightCoord[ NUM_SPOT_LIGHT_COORDS ];
#endif
#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
		uniform mat4 directionalShadowMatrix[ NUM_DIR_LIGHT_SHADOWS ];
		varying vec4 vDirectionalShadowCoord[ NUM_DIR_LIGHT_SHADOWS ];
		struct DirectionalLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform DirectionalLightShadow directionalLightShadows[ NUM_DIR_LIGHT_SHADOWS ];
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
		struct SpotLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
		};
		uniform SpotLightShadow spotLightShadows[ NUM_SPOT_LIGHT_SHADOWS ];
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		uniform mat4 pointShadowMatrix[ NUM_POINT_LIGHT_SHADOWS ];
		varying vec4 vPointShadowCoord[ NUM_POINT_LIGHT_SHADOWS ];
		struct PointLightShadow {
			float shadowIntensity;
			float shadowBias;
			float shadowNormalBias;
			float shadowRadius;
			vec2 shadowMapSize;
			float shadowCameraNear;
			float shadowCameraFar;
		};
		uniform PointLightShadow pointLightShadows[ NUM_POINT_LIGHT_SHADOWS ];
	#endif
#endif`,Mu=`#if ( defined( USE_SHADOWMAP ) && ( NUM_DIR_LIGHT_SHADOWS > 0 || NUM_POINT_LIGHT_SHADOWS > 0 ) ) || ( NUM_SPOT_LIGHT_COORDS > 0 )
	#ifdef HAS_NORMAL
		vec3 shadowWorldNormal = transformNormalByInverseViewMatrix( transformedNormal, viewMatrix );
	#else
		vec3 shadowWorldNormal = vec3( 0.0 );
	#endif
	vec4 shadowWorldPosition;
#endif
#if defined( USE_SHADOWMAP )
	#if NUM_DIR_LIGHT_SHADOWS > 0
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_DIR_LIGHT_SHADOWS; i ++ ) {
			shadowWorldPosition = worldPosition + vec4( shadowWorldNormal * directionalLightShadows[ i ].shadowNormalBias, 0 );
			vDirectionalShadowCoord[ i ] = directionalShadowMatrix[ i ] * shadowWorldPosition;
		}
		#pragma unroll_loop_end
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0
		#pragma unroll_loop_start
		for ( int i = 0; i < NUM_POINT_LIGHT_SHADOWS; i ++ ) {
			shadowWorldPosition = worldPosition + vec4( shadowWorldNormal * pointLightShadows[ i ].shadowNormalBias, 0 );
			vPointShadowCoord[ i ] = pointShadowMatrix[ i ] * shadowWorldPosition;
		}
		#pragma unroll_loop_end
	#endif
#endif
#if NUM_SPOT_LIGHT_COORDS > 0
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHT_COORDS; i ++ ) {
		shadowWorldPosition = worldPosition;
		#if ( defined( USE_SHADOWMAP ) && UNROLLED_LOOP_INDEX < NUM_SPOT_LIGHT_SHADOWS )
			shadowWorldPosition.xyz += shadowWorldNormal * spotLightShadows[ i ].shadowNormalBias;
		#endif
		vSpotLightCoord[ i ] = spotLightMatrix[ i ] * shadowWorldPosition;
	}
	#pragma unroll_loop_end
#endif`,Su=`float getShadowMask() {
	float shadow = 1.0;
	#ifdef USE_SHADOWMAP
	#if NUM_DIR_LIGHT_SHADOWS > 0
	DirectionalLightShadow directionalLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_DIR_LIGHT_SHADOWS; i ++ ) {
		directionalLight = directionalLightShadows[ i ];
		shadow *= receiveShadow ? getShadow( directionalShadowMap[ i ], directionalLight.shadowMapSize, directionalLight.shadowIntensity, directionalLight.shadowBias, directionalLight.shadowRadius, vDirectionalShadowCoord[ i ] ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#if NUM_SPOT_LIGHT_SHADOWS > 0
	SpotLightShadow spotLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_SPOT_LIGHT_SHADOWS; i ++ ) {
		spotLight = spotLightShadows[ i ];
		shadow *= receiveShadow ? getShadow( spotShadowMap[ i ], spotLight.shadowMapSize, spotLight.shadowIntensity, spotLight.shadowBias, spotLight.shadowRadius, vSpotLightCoord[ i ] ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#if NUM_POINT_LIGHT_SHADOWS > 0 && ( defined( SHADOWMAP_TYPE_PCF ) || defined( SHADOWMAP_TYPE_BASIC ) )
	PointLightShadow pointLight;
	#pragma unroll_loop_start
	for ( int i = 0; i < NUM_POINT_LIGHT_SHADOWS; i ++ ) {
		pointLight = pointLightShadows[ i ];
		shadow *= receiveShadow ? getPointShadow( pointShadowMap[ i ], pointLight.shadowMapSize, pointLight.shadowIntensity, pointLight.shadowBias, pointLight.shadowRadius, vPointShadowCoord[ i ], pointLight.shadowCameraNear, pointLight.shadowCameraFar ) : 1.0;
	}
	#pragma unroll_loop_end
	#endif
	#endif
	return shadow;
}`,bu=`#ifdef USE_SKINNING
	mat4 boneMatX = getBoneMatrix( skinIndex.x );
	mat4 boneMatY = getBoneMatrix( skinIndex.y );
	mat4 boneMatZ = getBoneMatrix( skinIndex.z );
	mat4 boneMatW = getBoneMatrix( skinIndex.w );
#endif`,Tu=`#ifdef USE_SKINNING
	uniform mat4 bindMatrix;
	uniform mat4 bindMatrixInverse;
	uniform highp sampler2D boneTexture;
	mat4 getBoneMatrix( const in float i ) {
		int size = textureSize( boneTexture, 0 ).x;
		int j = int( i ) * 4;
		int x = j % size;
		int y = j / size;
		vec4 v1 = texelFetch( boneTexture, ivec2( x, y ), 0 );
		vec4 v2 = texelFetch( boneTexture, ivec2( x + 1, y ), 0 );
		vec4 v3 = texelFetch( boneTexture, ivec2( x + 2, y ), 0 );
		vec4 v4 = texelFetch( boneTexture, ivec2( x + 3, y ), 0 );
		return mat4( v1, v2, v3, v4 );
	}
#endif`,Eu=`#ifdef USE_SKINNING
	vec4 skinVertex = bindMatrix * vec4( transformed, 1.0 );
	vec4 skinned = vec4( 0.0 );
	skinned += boneMatX * skinVertex * skinWeight.x;
	skinned += boneMatY * skinVertex * skinWeight.y;
	skinned += boneMatZ * skinVertex * skinWeight.z;
	skinned += boneMatW * skinVertex * skinWeight.w;
	transformed = ( bindMatrixInverse * skinned ).xyz;
#endif`,Au=`#ifdef USE_SKINNING
	mat4 skinMatrix = mat4( 0.0 );
	skinMatrix += skinWeight.x * boneMatX;
	skinMatrix += skinWeight.y * boneMatY;
	skinMatrix += skinWeight.z * boneMatZ;
	skinMatrix += skinWeight.w * boneMatW;
	skinMatrix = bindMatrixInverse * skinMatrix * bindMatrix;
	objectNormal = vec4( skinMatrix * vec4( objectNormal, 0.0 ) ).xyz;
	#ifdef USE_TANGENT
		objectTangent = vec4( skinMatrix * vec4( objectTangent, 0.0 ) ).xyz;
	#endif
#endif`,wu=`float specularStrength;
#ifdef USE_SPECULARMAP
	vec4 texelSpecular = texture2D( specularMap, vSpecularMapUv );
	specularStrength = texelSpecular.r;
#else
	specularStrength = 1.0;
#endif`,Cu=`#ifdef USE_SPECULARMAP
	uniform sampler2D specularMap;
#endif`,Ru=`#if defined( TONE_MAPPING )
	gl_FragColor.rgb = toneMapping( gl_FragColor.rgb );
#endif`,Pu=`#ifndef saturate
#define saturate( a ) clamp( a, 0.0, 1.0 )
#endif
uniform float toneMappingExposure;
vec3 LinearToneMapping( vec3 color ) {
	return saturate( toneMappingExposure * color );
}
vec3 ReinhardToneMapping( vec3 color ) {
	color *= toneMappingExposure;
	return saturate( color / ( vec3( 1.0 ) + color ) );
}
vec3 CineonToneMapping( vec3 color ) {
	color *= toneMappingExposure;
	color = max( vec3( 0.0 ), color - 0.004 );
	return pow( ( color * ( 6.2 * color + 0.5 ) ) / ( color * ( 6.2 * color + 1.7 ) + 0.06 ), vec3( 2.2 ) );
}
vec3 RRTAndODTFit( vec3 v ) {
	vec3 a = v * ( v + 0.0245786 ) - 0.000090537;
	vec3 b = v * ( 0.983729 * v + 0.4329510 ) + 0.238081;
	return a / b;
}
vec3 ACESFilmicToneMapping( vec3 color ) {
	const mat3 ACESInputMat = mat3(
		vec3( 0.59719, 0.07600, 0.02840 ),		vec3( 0.35458, 0.90834, 0.13383 ),
		vec3( 0.04823, 0.01566, 0.83777 )
	);
	const mat3 ACESOutputMat = mat3(
		vec3(  1.60475, -0.10208, -0.00327 ),		vec3( -0.53108,  1.10813, -0.07276 ),
		vec3( -0.07367, -0.00605,  1.07602 )
	);
	color *= toneMappingExposure / 0.6;
	color = ACESInputMat * color;
	color = RRTAndODTFit( color );
	color = ACESOutputMat * color;
	return saturate( color );
}
const mat3 LINEAR_REC2020_TO_LINEAR_SRGB = mat3(
	vec3( 1.6605, - 0.1246, - 0.0182 ),
	vec3( - 0.5876, 1.1329, - 0.1006 ),
	vec3( - 0.0728, - 0.0083, 1.1187 )
);
const mat3 LINEAR_SRGB_TO_LINEAR_REC2020 = mat3(
	vec3( 0.6274, 0.0691, 0.0164 ),
	vec3( 0.3293, 0.9195, 0.0880 ),
	vec3( 0.0433, 0.0113, 0.8956 )
);
vec3 agxDefaultContrastApprox( vec3 x ) {
	vec3 x2 = x * x;
	vec3 x4 = x2 * x2;
	return + 15.5 * x4 * x2
		- 40.14 * x4 * x
		+ 31.96 * x4
		- 6.868 * x2 * x
		+ 0.4298 * x2
		+ 0.1191 * x
		- 0.00232;
}
vec3 AgXToneMapping( vec3 color ) {
	const mat3 AgXInsetMatrix = mat3(
		vec3( 0.856627153315983, 0.137318972929847, 0.11189821299995 ),
		vec3( 0.0951212405381588, 0.761241990602591, 0.0767994186031903 ),
		vec3( 0.0482516061458583, 0.101439036467562, 0.811302368396859 )
	);
	const mat3 AgXOutsetMatrix = mat3(
		vec3( 1.1271005818144368, - 0.1413297634984383, - 0.14132976349843826 ),
		vec3( - 0.11060664309660323, 1.157823702216272, - 0.11060664309660294 ),
		vec3( - 0.016493938717834573, - 0.016493938717834257, 1.2519364065950405 )
	);
	const float AgxMinEv = - 12.47393;	const float AgxMaxEv = 4.026069;
	color *= toneMappingExposure;
	color = LINEAR_SRGB_TO_LINEAR_REC2020 * color;
	color = AgXInsetMatrix * color;
	color = max( color, 1e-10 );	color = log2( color );
	color = ( color - AgxMinEv ) / ( AgxMaxEv - AgxMinEv );
	color = clamp( color, 0.0, 1.0 );
	color = agxDefaultContrastApprox( color );
	color = AgXOutsetMatrix * color;
	color = pow( max( vec3( 0.0 ), color ), vec3( 2.2 ) );
	color = LINEAR_REC2020_TO_LINEAR_SRGB * color;
	color = clamp( color, 0.0, 1.0 );
	return color;
}
vec3 NeutralToneMapping( vec3 color ) {
	const float StartCompression = 0.8 - 0.04;
	const float Desaturation = 0.15;
	color *= toneMappingExposure;
	float x = min( color.r, min( color.g, color.b ) );
	float offset = x < 0.08 ? x - 6.25 * x * x : 0.04;
	color -= offset;
	float peak = max( color.r, max( color.g, color.b ) );
	if ( peak < StartCompression ) return color;
	float d = 1. - StartCompression;
	float newPeak = 1. - d * d / ( peak + d - StartCompression );
	color *= newPeak / peak;
	float g = 1. - 1. / ( Desaturation * ( peak - newPeak ) + 1. );
	return mix( color, vec3( newPeak ), g );
}
vec3 CustomToneMapping( vec3 color ) { return color; }`,Iu=`#ifdef USE_TRANSMISSION
	material.transmission = transmission;
	material.transmissionAlpha = 1.0;
	material.thickness = thickness;
	material.attenuationDistance = attenuationDistance;
	material.attenuationColor = attenuationColor;
	#ifdef USE_TRANSMISSIONMAP
		material.transmission *= texture2D( transmissionMap, vTransmissionMapUv ).r;
	#endif
	#ifdef USE_THICKNESSMAP
		material.thickness *= texture2D( thicknessMap, vThicknessMapUv ).g;
	#endif
	vec3 pos = vWorldPosition;
	vec3 v = normalize( cameraPosition - pos );
	vec3 n = transformNormalByInverseViewMatrix( normal, viewMatrix );
	vec4 transmitted = getIBLVolumeRefraction(
		n, v, material.roughness, material.diffuseContribution, material.specularColorBlended, material.specularF90,
		pos, modelMatrix, viewMatrix, projectionMatrix, material.dispersion, material.ior, material.thickness,
		material.attenuationColor, material.attenuationDistance );
	material.transmissionAlpha = mix( material.transmissionAlpha, transmitted.a, material.transmission );
	totalDiffuse = mix( totalDiffuse, transmitted.rgb, material.transmission );
#endif`,Lu=`#ifdef USE_TRANSMISSION
	uniform float transmission;
	uniform float thickness;
	uniform float attenuationDistance;
	uniform vec3 attenuationColor;
	#ifdef USE_TRANSMISSIONMAP
		uniform sampler2D transmissionMap;
	#endif
	#ifdef USE_THICKNESSMAP
		uniform sampler2D thicknessMap;
	#endif
	uniform vec2 transmissionSamplerSize;
	uniform sampler2D transmissionSamplerMap;
	uniform mat4 modelMatrix;
	uniform mat4 projectionMatrix;
	varying vec3 vWorldPosition;
	float w0( float a ) {
		return ( 1.0 / 6.0 ) * ( a * ( a * ( - a + 3.0 ) - 3.0 ) + 1.0 );
	}
	float w1( float a ) {
		return ( 1.0 / 6.0 ) * ( a *  a * ( 3.0 * a - 6.0 ) + 4.0 );
	}
	float w2( float a ){
		return ( 1.0 / 6.0 ) * ( a * ( a * ( - 3.0 * a + 3.0 ) + 3.0 ) + 1.0 );
	}
	float w3( float a ) {
		return ( 1.0 / 6.0 ) * ( a * a * a );
	}
	float g0( float a ) {
		return w0( a ) + w1( a );
	}
	float g1( float a ) {
		return w2( a ) + w3( a );
	}
	float h0( float a ) {
		return - 1.0 + w1( a ) / ( w0( a ) + w1( a ) );
	}
	float h1( float a ) {
		return 1.0 + w3( a ) / ( w2( a ) + w3( a ) );
	}
	vec4 bicubic( sampler2D tex, vec2 uv, vec4 texelSize, float lod ) {
		uv = uv * texelSize.zw + 0.5;
		vec2 iuv = floor( uv );
		vec2 fuv = fract( uv );
		float g0x = g0( fuv.x );
		float g1x = g1( fuv.x );
		float h0x = h0( fuv.x );
		float h1x = h1( fuv.x );
		float h0y = h0( fuv.y );
		float h1y = h1( fuv.y );
		vec2 p0 = ( vec2( iuv.x + h0x, iuv.y + h0y ) - 0.5 ) * texelSize.xy;
		vec2 p1 = ( vec2( iuv.x + h1x, iuv.y + h0y ) - 0.5 ) * texelSize.xy;
		vec2 p2 = ( vec2( iuv.x + h0x, iuv.y + h1y ) - 0.5 ) * texelSize.xy;
		vec2 p3 = ( vec2( iuv.x + h1x, iuv.y + h1y ) - 0.5 ) * texelSize.xy;
		return g0( fuv.y ) * ( g0x * textureLod( tex, p0, lod ) + g1x * textureLod( tex, p1, lod ) ) +
			g1( fuv.y ) * ( g0x * textureLod( tex, p2, lod ) + g1x * textureLod( tex, p3, lod ) );
	}
	vec4 textureBicubic( sampler2D sampler, vec2 uv, float lod ) {
		vec2 fLodSize = vec2( textureSize( sampler, int( lod ) ) );
		vec2 cLodSize = vec2( textureSize( sampler, int( lod + 1.0 ) ) );
		vec2 fLodSizeInv = 1.0 / fLodSize;
		vec2 cLodSizeInv = 1.0 / cLodSize;
		vec4 fSample = bicubic( sampler, uv, vec4( fLodSizeInv, fLodSize ), floor( lod ) );
		vec4 cSample = bicubic( sampler, uv, vec4( cLodSizeInv, cLodSize ), ceil( lod ) );
		return mix( fSample, cSample, fract( lod ) );
	}
	vec3 getVolumeTransmissionRay( const in vec3 n, const in vec3 v, const in float thickness, const in float ior, const in mat4 modelMatrix ) {
		vec3 refractionVector = refract( - v, normalize( n ), 1.0 / ior );
		vec3 modelScale;
		modelScale.x = length( vec3( modelMatrix[ 0 ].xyz ) );
		modelScale.y = length( vec3( modelMatrix[ 1 ].xyz ) );
		modelScale.z = length( vec3( modelMatrix[ 2 ].xyz ) );
		return normalize( refractionVector ) * thickness * modelScale;
	}
	float applyIorToRoughness( const in float roughness, const in float ior ) {
		return roughness * clamp( ior * 2.0 - 2.0, 0.0, 1.0 );
	}
	vec4 getTransmissionSample( const in vec2 fragCoord, const in float roughness, const in float ior ) {
		float lod = log2( transmissionSamplerSize.x ) * applyIorToRoughness( roughness, ior );
		return textureBicubic( transmissionSamplerMap, fragCoord.xy, lod );
	}
	vec3 volumeAttenuation( const in float transmissionDistance, const in vec3 attenuationColor, const in float attenuationDistance ) {
		if ( isinf( attenuationDistance ) ) {
			return vec3( 1.0 );
		} else {
			vec3 attenuationCoefficient = -log( attenuationColor ) / attenuationDistance;
			vec3 transmittance = exp( - attenuationCoefficient * transmissionDistance );			return transmittance;
		}
	}
	vec4 getIBLVolumeRefraction( const in vec3 n, const in vec3 v, const in float roughness, const in vec3 diffuseColor,
		const in vec3 specularColor, const in float specularF90, const in vec3 position, const in mat4 modelMatrix,
		const in mat4 viewMatrix, const in mat4 projMatrix, const in float dispersion, const in float ior, const in float thickness,
		const in vec3 attenuationColor, const in float attenuationDistance ) {
		vec4 transmittedLight;
		vec3 transmittance;
		#ifdef USE_DISPERSION
			float halfSpread = ( ior - 1.0 ) * 0.025 * dispersion;
			vec3 iors = vec3( ior - halfSpread, ior, ior + halfSpread );
			for ( int i = 0; i < 3; i ++ ) {
				vec3 transmissionRay = getVolumeTransmissionRay( n, v, thickness, iors[ i ], modelMatrix );
				vec3 refractedRayExit = position + transmissionRay;
				vec4 ndcPos = projMatrix * viewMatrix * vec4( refractedRayExit, 1.0 );
				vec2 refractionCoords = ndcPos.xy / ndcPos.w;
				refractionCoords += 1.0;
				refractionCoords /= 2.0;
				vec4 transmissionSample = getTransmissionSample( refractionCoords, roughness, iors[ i ] );
				transmittedLight[ i ] = transmissionSample[ i ];
				transmittedLight.a += transmissionSample.a;
				transmittance[ i ] = diffuseColor[ i ] * volumeAttenuation( length( transmissionRay ), attenuationColor, attenuationDistance )[ i ];
			}
			transmittedLight.a /= 3.0;
		#else
			vec3 transmissionRay = getVolumeTransmissionRay( n, v, thickness, ior, modelMatrix );
			vec3 refractedRayExit = position + transmissionRay;
			vec4 ndcPos = projMatrix * viewMatrix * vec4( refractedRayExit, 1.0 );
			vec2 refractionCoords = ndcPos.xy / ndcPos.w;
			refractionCoords += 1.0;
			refractionCoords /= 2.0;
			transmittedLight = getTransmissionSample( refractionCoords, roughness, ior );
			transmittance = diffuseColor * volumeAttenuation( length( transmissionRay ), attenuationColor, attenuationDistance );
		#endif
		vec3 attenuatedColor = transmittance * transmittedLight.rgb;
		vec3 F = EnvironmentBRDF( n, v, specularColor, specularF90, roughness );
		float transmittanceFactor = ( transmittance.r + transmittance.g + transmittance.b ) / 3.0;
		return vec4( ( 1.0 - F ) * attenuatedColor, 1.0 - ( 1.0 - transmittedLight.a ) * transmittanceFactor );
	}
#endif`,Du=`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	varying vec2 vUv;
#endif
#ifdef USE_MAP
	varying vec2 vMapUv;
#endif
#ifdef USE_ALPHAMAP
	varying vec2 vAlphaMapUv;
#endif
#ifdef USE_LIGHTMAP
	varying vec2 vLightMapUv;
#endif
#ifdef USE_AOMAP
	varying vec2 vAoMapUv;
#endif
#ifdef USE_BUMPMAP
	varying vec2 vBumpMapUv;
#endif
#ifdef USE_NORMALMAP
	varying vec2 vNormalMapUv;
#endif
#ifdef USE_EMISSIVEMAP
	varying vec2 vEmissiveMapUv;
#endif
#ifdef USE_METALNESSMAP
	varying vec2 vMetalnessMapUv;
#endif
#ifdef USE_ROUGHNESSMAP
	varying vec2 vRoughnessMapUv;
#endif
#ifdef USE_ANISOTROPYMAP
	varying vec2 vAnisotropyMapUv;
#endif
#ifdef USE_CLEARCOATMAP
	varying vec2 vClearcoatMapUv;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	varying vec2 vClearcoatNormalMapUv;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	varying vec2 vClearcoatRoughnessMapUv;
#endif
#ifdef USE_IRIDESCENCEMAP
	varying vec2 vIridescenceMapUv;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	varying vec2 vIridescenceThicknessMapUv;
#endif
#ifdef USE_SHEEN_COLORMAP
	varying vec2 vSheenColorMapUv;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	varying vec2 vSheenRoughnessMapUv;
#endif
#ifdef USE_SPECULARMAP
	varying vec2 vSpecularMapUv;
#endif
#ifdef USE_SPECULAR_COLORMAP
	varying vec2 vSpecularColorMapUv;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	varying vec2 vSpecularIntensityMapUv;
#endif
#ifdef USE_TRANSMISSIONMAP
	uniform mat3 transmissionMapTransform;
	varying vec2 vTransmissionMapUv;
#endif
#ifdef USE_THICKNESSMAP
	uniform mat3 thicknessMapTransform;
	varying vec2 vThicknessMapUv;
#endif`,Uu=`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	varying vec2 vUv;
#endif
#ifdef USE_MAP
	uniform mat3 mapTransform;
	varying vec2 vMapUv;
#endif
#ifdef USE_ALPHAMAP
	uniform mat3 alphaMapTransform;
	varying vec2 vAlphaMapUv;
#endif
#ifdef USE_LIGHTMAP
	uniform mat3 lightMapTransform;
	varying vec2 vLightMapUv;
#endif
#ifdef USE_AOMAP
	uniform mat3 aoMapTransform;
	varying vec2 vAoMapUv;
#endif
#ifdef USE_BUMPMAP
	uniform mat3 bumpMapTransform;
	varying vec2 vBumpMapUv;
#endif
#ifdef USE_NORMALMAP
	uniform mat3 normalMapTransform;
	varying vec2 vNormalMapUv;
#endif
#ifdef USE_DISPLACEMENTMAP
	uniform mat3 displacementMapTransform;
	varying vec2 vDisplacementMapUv;
#endif
#ifdef USE_EMISSIVEMAP
	uniform mat3 emissiveMapTransform;
	varying vec2 vEmissiveMapUv;
#endif
#ifdef USE_METALNESSMAP
	uniform mat3 metalnessMapTransform;
	varying vec2 vMetalnessMapUv;
#endif
#ifdef USE_ROUGHNESSMAP
	uniform mat3 roughnessMapTransform;
	varying vec2 vRoughnessMapUv;
#endif
#ifdef USE_ANISOTROPYMAP
	uniform mat3 anisotropyMapTransform;
	varying vec2 vAnisotropyMapUv;
#endif
#ifdef USE_CLEARCOATMAP
	uniform mat3 clearcoatMapTransform;
	varying vec2 vClearcoatMapUv;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	uniform mat3 clearcoatNormalMapTransform;
	varying vec2 vClearcoatNormalMapUv;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	uniform mat3 clearcoatRoughnessMapTransform;
	varying vec2 vClearcoatRoughnessMapUv;
#endif
#ifdef USE_SHEEN_COLORMAP
	uniform mat3 sheenColorMapTransform;
	varying vec2 vSheenColorMapUv;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	uniform mat3 sheenRoughnessMapTransform;
	varying vec2 vSheenRoughnessMapUv;
#endif
#ifdef USE_IRIDESCENCEMAP
	uniform mat3 iridescenceMapTransform;
	varying vec2 vIridescenceMapUv;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	uniform mat3 iridescenceThicknessMapTransform;
	varying vec2 vIridescenceThicknessMapUv;
#endif
#ifdef USE_SPECULARMAP
	uniform mat3 specularMapTransform;
	varying vec2 vSpecularMapUv;
#endif
#ifdef USE_SPECULAR_COLORMAP
	uniform mat3 specularColorMapTransform;
	varying vec2 vSpecularColorMapUv;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	uniform mat3 specularIntensityMapTransform;
	varying vec2 vSpecularIntensityMapUv;
#endif
#ifdef USE_TRANSMISSIONMAP
	uniform mat3 transmissionMapTransform;
	varying vec2 vTransmissionMapUv;
#endif
#ifdef USE_THICKNESSMAP
	uniform mat3 thicknessMapTransform;
	varying vec2 vThicknessMapUv;
#endif`,Nu=`#if defined( USE_UV ) || defined( USE_ANISOTROPY )
	vUv = vec3( uv, 1 ).xy;
#endif
#ifdef USE_MAP
	vMapUv = ( mapTransform * vec3( MAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ALPHAMAP
	vAlphaMapUv = ( alphaMapTransform * vec3( ALPHAMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_LIGHTMAP
	vLightMapUv = ( lightMapTransform * vec3( LIGHTMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_AOMAP
	vAoMapUv = ( aoMapTransform * vec3( AOMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_BUMPMAP
	vBumpMapUv = ( bumpMapTransform * vec3( BUMPMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_NORMALMAP
	vNormalMapUv = ( normalMapTransform * vec3( NORMALMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_DISPLACEMENTMAP
	vDisplacementMapUv = ( displacementMapTransform * vec3( DISPLACEMENTMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_EMISSIVEMAP
	vEmissiveMapUv = ( emissiveMapTransform * vec3( EMISSIVEMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_METALNESSMAP
	vMetalnessMapUv = ( metalnessMapTransform * vec3( METALNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ROUGHNESSMAP
	vRoughnessMapUv = ( roughnessMapTransform * vec3( ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_ANISOTROPYMAP
	vAnisotropyMapUv = ( anisotropyMapTransform * vec3( ANISOTROPYMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOATMAP
	vClearcoatMapUv = ( clearcoatMapTransform * vec3( CLEARCOATMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOAT_NORMALMAP
	vClearcoatNormalMapUv = ( clearcoatNormalMapTransform * vec3( CLEARCOAT_NORMALMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_CLEARCOAT_ROUGHNESSMAP
	vClearcoatRoughnessMapUv = ( clearcoatRoughnessMapTransform * vec3( CLEARCOAT_ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_IRIDESCENCEMAP
	vIridescenceMapUv = ( iridescenceMapTransform * vec3( IRIDESCENCEMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_IRIDESCENCE_THICKNESSMAP
	vIridescenceThicknessMapUv = ( iridescenceThicknessMapTransform * vec3( IRIDESCENCE_THICKNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SHEEN_COLORMAP
	vSheenColorMapUv = ( sheenColorMapTransform * vec3( SHEEN_COLORMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SHEEN_ROUGHNESSMAP
	vSheenRoughnessMapUv = ( sheenRoughnessMapTransform * vec3( SHEEN_ROUGHNESSMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULARMAP
	vSpecularMapUv = ( specularMapTransform * vec3( SPECULARMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULAR_COLORMAP
	vSpecularColorMapUv = ( specularColorMapTransform * vec3( SPECULAR_COLORMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_SPECULAR_INTENSITYMAP
	vSpecularIntensityMapUv = ( specularIntensityMapTransform * vec3( SPECULAR_INTENSITYMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_TRANSMISSIONMAP
	vTransmissionMapUv = ( transmissionMapTransform * vec3( TRANSMISSIONMAP_UV, 1 ) ).xy;
#endif
#ifdef USE_THICKNESSMAP
	vThicknessMapUv = ( thicknessMapTransform * vec3( THICKNESSMAP_UV, 1 ) ).xy;
#endif`,Fu=`#if defined( USE_ENVMAP ) || defined( DISTANCE ) || defined ( USE_SHADOWMAP ) || defined ( USE_TRANSMISSION ) || NUM_SPOT_LIGHT_COORDS > 0
	vec4 worldPosition = vec4( transformed, 1.0 );
	#ifdef USE_BATCHING
		worldPosition = batchingMatrix * worldPosition;
	#endif
	#ifdef USE_INSTANCING
		worldPosition = instanceMatrix * worldPosition;
	#endif
	worldPosition = modelMatrix * worldPosition;
#endif`,Ou=`varying vec2 vUv;
uniform mat3 uvTransform;
void main() {
	vUv = ( uvTransform * vec3( uv, 1 ) ).xy;
	gl_Position = vec4( position.xy, 1.0, 1.0 );
}`,Bu=`uniform sampler2D t2D;
uniform float backgroundIntensity;
varying vec2 vUv;
void main() {
	vec4 texColor = texture2D( t2D, vUv );
	#ifdef DECODE_VIDEO_TEXTURE
		texColor = vec4( mix( pow( texColor.rgb * 0.9478672986 + vec3( 0.0521327014 ), vec3( 2.4 ) ), texColor.rgb * 0.0773993808, vec3( lessThanEqual( texColor.rgb, vec3( 0.04045 ) ) ) ), texColor.w );
	#endif
	texColor.rgb *= backgroundIntensity;
	gl_FragColor = texColor;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,zu=`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
	gl_Position.z = gl_Position.w;
}`,Vu=`#ifdef ENVMAP_TYPE_CUBE
	uniform samplerCube envMap;
#elif defined( ENVMAP_TYPE_CUBE_UV )
	uniform sampler2D envMap;
#endif
uniform float backgroundBlurriness;
uniform float backgroundIntensity;
uniform mat3 backgroundRotation;
varying vec3 vWorldDirection;
#include <cube_uv_reflection_fragment>
void main() {
	#ifdef ENVMAP_TYPE_CUBE
		vec4 texColor = textureCube( envMap, backgroundRotation * vWorldDirection );
	#elif defined( ENVMAP_TYPE_CUBE_UV )
		vec4 texColor = textureCubeUV( envMap, backgroundRotation * vWorldDirection, backgroundBlurriness );
	#else
		vec4 texColor = vec4( 0.0, 0.0, 0.0, 1.0 );
	#endif
	texColor.rgb *= backgroundIntensity;
	gl_FragColor = texColor;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,ku=`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
	gl_Position.z = gl_Position.w;
}`,Gu=`uniform samplerCube tCube;
uniform float tFlip;
uniform float opacity;
varying vec3 vWorldDirection;
void main() {
	vec4 texColor = textureCube( tCube, vec3( tFlip * vWorldDirection.x, vWorldDirection.yz ) );
	gl_FragColor = texColor;
	gl_FragColor.a *= opacity;
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,Hu=`#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
varying vec2 vHighPrecisionZW;
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <skinbase_vertex>
	#include <morphinstance_vertex>
	#ifdef USE_DISPLACEMENTMAP
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vHighPrecisionZW = gl_Position.zw;
}`,Wu=`#if DEPTH_PACKING == 3200
	uniform float opacity;
#endif
#include <common>
#include <packing>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
varying vec2 vHighPrecisionZW;
void main() {
	vec4 diffuseColor = vec4( 1.0 );
	#include <clipping_planes_fragment>
	#if DEPTH_PACKING == 3200
		diffuseColor.a = opacity;
	#endif
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <logdepthbuf_fragment>
	#ifdef USE_REVERSED_DEPTH_BUFFER
		float fragCoordZ = vHighPrecisionZW[ 0 ] / vHighPrecisionZW[ 1 ];
	#else
		float fragCoordZ = 0.5 * vHighPrecisionZW[ 0 ] / vHighPrecisionZW[ 1 ] + 0.5;
	#endif
	#if DEPTH_PACKING == 3200
		gl_FragColor = vec4( vec3( 1.0 - fragCoordZ ), opacity );
	#elif DEPTH_PACKING == 3201
		gl_FragColor = packDepthToRGBA( fragCoordZ );
	#elif DEPTH_PACKING == 3202
		gl_FragColor = vec4( packDepthToRGB( fragCoordZ ), 1.0 );
	#elif DEPTH_PACKING == 3203
		gl_FragColor = vec4( packDepthToRG( fragCoordZ ), 0.0, 1.0 );
	#endif
}`,Xu=`#define DISTANCE
varying vec3 vWorldPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <skinbase_vertex>
	#include <morphinstance_vertex>
	#ifdef USE_DISPLACEMENTMAP
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <worldpos_vertex>
	#include <clipping_planes_vertex>
	vWorldPosition = worldPosition.xyz;
}`,qu=`#define DISTANCE
uniform vec3 referencePosition;
uniform float nearDistance;
uniform float farDistance;
varying vec3 vWorldPosition;
#include <common>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( 1.0 );
	#include <clipping_planes_fragment>
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	float dist = length( vWorldPosition - referencePosition );
	dist = ( dist - nearDistance ) / ( farDistance - nearDistance );
	dist = saturate( dist );
	gl_FragColor = vec4( dist, 0.0, 0.0, 1.0 );
}`,Yu=`varying vec3 vWorldDirection;
#include <common>
void main() {
	vWorldDirection = transformDirection( position, modelMatrix );
	#include <begin_vertex>
	#include <project_vertex>
}`,Zu=`uniform sampler2D tEquirect;
varying vec3 vWorldDirection;
#include <common>
void main() {
	vec3 direction = normalize( vWorldDirection );
	vec2 sampleUV = equirectUv( direction );
	gl_FragColor = texture2D( tEquirect, sampleUV );
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
}`,Ju=`uniform float scale;
attribute float lineDistance;
varying float vLineDistance;
#include <common>
#include <uv_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	vLineDistance = scale * lineDistance;
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
}`,$u=`uniform vec3 diffuse;
uniform float opacity;
uniform float dashSize;
uniform float totalSize;
varying float vLineDistance;
#include <common>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	if ( mod( vLineDistance, totalSize ) > dashSize ) {
		discard;
	}
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
}`,Ku=`#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#if defined ( USE_ENVMAP ) || defined ( USE_SKINNING )
		#include <beginnormal_vertex>
		#include <morphnormal_vertex>
		#include <skinbase_vertex>
		#include <skinnormal_vertex>
		#include <defaultnormal_vertex>
	#endif
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <fog_vertex>
}`,Qu=`uniform vec3 diffuse;
uniform float opacity;
#ifndef FLAT_SHADED
	varying vec3 vNormal;
#endif
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <fog_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	#ifdef USE_LIGHTMAP
		vec4 lightMapTexel = texture2D( lightMap, vLightMapUv );
		reflectedLight.indirectDiffuse += lightMapTexel.rgb * lightMapIntensity * RECIPROCAL_PI;
	#else
		reflectedLight.indirectDiffuse += vec3( 1.0 );
	#endif
	#include <aomap_fragment>
	reflectedLight.indirectDiffuse *= diffuseColor.rgb;
	vec3 outgoingLight = reflectedLight.indirectDiffuse;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,ju=`#define LAMBERT
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,ed=`#define LAMBERT
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float opacity;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <cube_uv_reflection_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <envmap_physical_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_lambert_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_lambert_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + totalEmissiveRadiance;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,td=`#define MATCAP
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <color_pars_vertex>
#include <displacementmap_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
	vViewPosition = - mvPosition.xyz;
}`,nd=`#define MATCAP
uniform vec3 diffuse;
uniform float opacity;
uniform sampler2D matcap;
varying vec3 vViewPosition;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <normal_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	vec3 viewDir = normalize( vViewPosition );
	vec3 x = normalize( vec3( viewDir.z, 0.0, - viewDir.x ) );
	vec3 y = cross( viewDir, x );
	vec2 uv = vec2( dot( x, normal ), dot( y, normal ) ) * 0.495 + 0.5;
	#ifdef USE_MATCAP
		vec4 matcapColor = texture2D( matcap, uv );
	#else
		vec4 matcapColor = vec4( vec3( mix( 0.2, 0.8, uv.y ) ), 1.0 );
	#endif
	vec3 outgoingLight = diffuseColor.rgb * matcapColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,id=`#define NORMAL
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	varying vec3 vViewPosition;
#endif
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	vViewPosition = - mvPosition.xyz;
#endif
}`,sd=`#define NORMAL
uniform float opacity;
#if defined( FLAT_SHADED ) || defined( USE_BUMPMAP ) || defined( USE_NORMALMAP_TANGENTSPACE )
	varying vec3 vViewPosition;
#endif
#include <uv_pars_fragment>
#include <normal_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( 0.0, 0.0, 0.0, opacity );
	#include <clipping_planes_fragment>
	#include <logdepthbuf_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	gl_FragColor = vec4( normalize( normal ) * 0.5 + 0.5, diffuseColor.a );
	#ifdef OPAQUE
		gl_FragColor.a = 1.0;
	#endif
}`,rd=`#define PHONG
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <envmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <envmap_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,ad=`#define PHONG
uniform vec3 diffuse;
uniform vec3 emissive;
uniform vec3 specular;
uniform float shininess;
uniform float opacity;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <cube_uv_reflection_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_pars_fragment>
#include <envmap_physical_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_phong_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <specularmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <specularmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_phong_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + reflectedLight.directSpecular + reflectedLight.indirectSpecular + totalEmissiveRadiance;
	#include <envmap_fragment>
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,od=`#define STANDARD
varying vec3 vViewPosition;
#ifdef USE_TRANSMISSION
	varying vec3 vWorldPosition;
#endif
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
#ifdef USE_TRANSMISSION
	vWorldPosition = worldPosition.xyz;
#endif
}`,ld=`#define STANDARD
#ifdef PHYSICAL
	#define IOR
	#define USE_SPECULAR
#endif
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float roughness;
uniform float metalness;
uniform float opacity;
#ifdef IOR
	uniform float ior;
#endif
#ifdef USE_SPECULAR
	uniform float specularIntensity;
	uniform vec3 specularColor;
	#ifdef USE_SPECULAR_COLORMAP
		uniform sampler2D specularColorMap;
	#endif
	#ifdef USE_SPECULAR_INTENSITYMAP
		uniform sampler2D specularIntensityMap;
	#endif
#endif
#ifdef USE_CLEARCOAT
	uniform float clearcoat;
	uniform float clearcoatRoughness;
#endif
#ifdef USE_DISPERSION
	uniform float dispersion;
#endif
#ifdef USE_IRIDESCENCE
	uniform float iridescence;
	uniform float iridescenceIOR;
	uniform float iridescenceThicknessMinimum;
	uniform float iridescenceThicknessMaximum;
#endif
#ifdef USE_SHEEN
	uniform vec3 sheenColor;
	uniform float sheenRoughness;
	#ifdef USE_SHEEN_COLORMAP
		uniform sampler2D sheenColorMap;
	#endif
	#ifdef USE_SHEEN_ROUGHNESSMAP
		uniform sampler2D sheenRoughnessMap;
	#endif
#endif
#ifdef USE_ANISOTROPY
	uniform vec2 anisotropyVector;
	#ifdef USE_ANISOTROPYMAP
		uniform sampler2D anisotropyMap;
	#endif
#endif
varying vec3 vViewPosition;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <iridescence_fragment>
#include <cube_uv_reflection_fragment>
#include <envmap_common_pars_fragment>
#include <envmap_physical_pars_fragment>
#include <fog_pars_fragment>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_physical_pars_fragment>
#include <transmission_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <clearcoat_pars_fragment>
#include <iridescence_pars_fragment>
#include <roughnessmap_pars_fragment>
#include <metalnessmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <roughnessmap_fragment>
	#include <metalnessmap_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <clearcoat_normal_fragment_begin>
	#include <clearcoat_normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_physical_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 totalDiffuse = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse;
	vec3 totalSpecular = reflectedLight.directSpecular + reflectedLight.indirectSpecular;
	#include <transmission_fragment>
	vec3 outgoingLight = totalDiffuse + totalSpecular + totalEmissiveRadiance;
	#ifdef USE_SHEEN
 
		outgoingLight = outgoingLight + sheenSpecularDirect + sheenSpecularIndirect;
 
 	#endif
	#ifdef USE_CLEARCOAT
		float dotNVcc = saturate( dot( geometryClearcoatNormal, geometryViewDir ) );
		vec3 Fcc = F_Schlick( material.clearcoatF0, material.clearcoatF90, dotNVcc );
		outgoingLight = outgoingLight * ( 1.0 - material.clearcoat * Fcc ) + ( clearcoatSpecularDirect + clearcoatSpecularIndirect ) * material.clearcoat;
	#endif
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,cd=`#define TOON
varying vec3 vViewPosition;
#include <common>
#include <batching_pars_vertex>
#include <uv_pars_vertex>
#include <displacementmap_pars_vertex>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <normal_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <shadowmap_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <normal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <displacementmap_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	vViewPosition = - mvPosition.xyz;
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,hd=`#define TOON
uniform vec3 diffuse;
uniform vec3 emissive;
uniform float opacity;
#include <common>
#include <dithering_pars_fragment>
#include <color_pars_fragment>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <aomap_pars_fragment>
#include <lightmap_pars_fragment>
#include <emissivemap_pars_fragment>
#include <gradientmap_pars_fragment>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <normal_pars_fragment>
#include <lights_toon_pars_fragment>
#include <shadowmap_pars_fragment>
#include <bumpmap_pars_fragment>
#include <normalmap_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	ReflectedLight reflectedLight = ReflectedLight( vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ), vec3( 0.0 ) );
	vec3 totalEmissiveRadiance = emissive;
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <color_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	#include <normal_fragment_begin>
	#include <normal_fragment_maps>
	#include <emissivemap_fragment>
	#include <lights_toon_fragment>
	#include <lights_fragment_begin>
	#include <lights_fragment_maps>
	#include <lights_fragment_end>
	#include <aomap_fragment>
	vec3 outgoingLight = reflectedLight.directDiffuse + reflectedLight.indirectDiffuse + totalEmissiveRadiance;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
	#include <dithering_fragment>
}`,ud=`uniform float size;
uniform float scale;
#include <common>
#include <color_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
#ifdef USE_POINTS_UV
	varying vec2 vUv;
	uniform mat3 uvTransform;
#endif
void main() {
	#ifdef USE_POINTS_UV
		vUv = ( uvTransform * vec3( uv, 1 ) ).xy;
	#endif
	#include <color_vertex>
	#include <morphinstance_vertex>
	#include <morphcolor_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <project_vertex>
	gl_PointSize = size;
	#ifdef USE_SIZEATTENUATION
		bool isPerspective = isPerspectiveMatrix( projectionMatrix );
		if ( isPerspective ) gl_PointSize *= ( scale / - mvPosition.z );
	#endif
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <worldpos_vertex>
	#include <fog_vertex>
}`,dd=`uniform vec3 diffuse;
uniform float opacity;
#include <common>
#include <color_pars_fragment>
#include <map_particle_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_particle_fragment>
	#include <color_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
}`,fd=`#include <common>
#include <batching_pars_vertex>
#include <fog_pars_vertex>
#include <morphtarget_pars_vertex>
#include <skinning_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <shadowmap_pars_vertex>
void main() {
	#include <batching_vertex>
	#include <beginnormal_vertex>
	#include <morphinstance_vertex>
	#include <morphnormal_vertex>
	#include <skinbase_vertex>
	#include <skinnormal_vertex>
	#include <defaultnormal_vertex>
	#include <begin_vertex>
	#include <morphtarget_vertex>
	#include <skinning_vertex>
	#include <project_vertex>
	#include <logdepthbuf_vertex>
	#include <worldpos_vertex>
	#include <shadowmap_vertex>
	#include <fog_vertex>
}`,pd=`uniform vec3 color;
uniform float opacity;
#include <common>
#include <fog_pars_fragment>
#include <bsdfs>
#include <lights_pars_begin>
#include <logdepthbuf_pars_fragment>
#include <shadowmap_pars_fragment>
#include <shadowmask_pars_fragment>
void main() {
	#include <logdepthbuf_fragment>
	gl_FragColor = vec4( color, opacity * ( 1.0 - getShadowMask() ) );
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
	#include <premultiplied_alpha_fragment>
}`,md=`uniform float rotation;
uniform vec2 center;
#include <common>
#include <uv_pars_vertex>
#include <fog_pars_vertex>
#include <logdepthbuf_pars_vertex>
#include <clipping_planes_pars_vertex>
void main() {
	#include <uv_vertex>
	vec4 mvPosition = modelViewMatrix[ 3 ];
	vec2 scale = vec2( length( modelMatrix[ 0 ].xyz ), length( modelMatrix[ 1 ].xyz ) );
	#ifndef USE_SIZEATTENUATION
		bool isPerspective = isPerspectiveMatrix( projectionMatrix );
		if ( isPerspective ) scale *= - mvPosition.z;
	#endif
	vec2 alignedPosition = ( position.xy - ( center - vec2( 0.5 ) ) ) * scale;
	vec2 rotatedPosition;
	rotatedPosition.x = cos( rotation ) * alignedPosition.x - sin( rotation ) * alignedPosition.y;
	rotatedPosition.y = sin( rotation ) * alignedPosition.x + cos( rotation ) * alignedPosition.y;
	mvPosition.xy += rotatedPosition;
	gl_Position = projectionMatrix * mvPosition;
	#include <logdepthbuf_vertex>
	#include <clipping_planes_vertex>
	#include <fog_vertex>
}`,gd=`uniform vec3 diffuse;
uniform float opacity;
#include <common>
#include <uv_pars_fragment>
#include <map_pars_fragment>
#include <alphamap_pars_fragment>
#include <alphatest_pars_fragment>
#include <alphahash_pars_fragment>
#include <fog_pars_fragment>
#include <logdepthbuf_pars_fragment>
#include <clipping_planes_pars_fragment>
void main() {
	vec4 diffuseColor = vec4( diffuse, opacity );
	#include <clipping_planes_fragment>
	vec3 outgoingLight = vec3( 0.0 );
	#include <logdepthbuf_fragment>
	#include <map_fragment>
	#include <alphamap_fragment>
	#include <alphatest_fragment>
	#include <alphahash_fragment>
	outgoingLight = diffuseColor.rgb;
	#include <opaque_fragment>
	#include <tonemapping_fragment>
	#include <colorspace_fragment>
	#include <fog_fragment>
}`,Fe={alphahash_fragment:Oc,alphahash_pars_fragment:Bc,alphamap_fragment:zc,alphamap_pars_fragment:Vc,alphatest_fragment:kc,alphatest_pars_fragment:Gc,aomap_fragment:Hc,aomap_pars_fragment:Wc,batching_pars_vertex:Xc,batching_vertex:qc,begin_vertex:Yc,beginnormal_vertex:Zc,bsdfs:Jc,iridescence_fragment:$c,bumpmap_pars_fragment:Kc,clipping_planes_fragment:Qc,clipping_planes_pars_fragment:jc,clipping_planes_pars_vertex:eh,clipping_planes_vertex:th,color_fragment:nh,color_pars_fragment:ih,color_pars_vertex:sh,color_vertex:rh,common:ah,cube_uv_reflection_fragment:oh,defaultnormal_vertex:lh,displacementmap_pars_vertex:ch,displacementmap_vertex:hh,emissivemap_fragment:uh,emissivemap_pars_fragment:dh,colorspace_fragment:fh,colorspace_pars_fragment:ph,envmap_fragment:mh,envmap_common_pars_fragment:gh,envmap_pars_fragment:_h,envmap_pars_vertex:xh,envmap_physical_pars_fragment:Rh,envmap_vertex:vh,fog_vertex:yh,fog_pars_vertex:Mh,fog_fragment:Sh,fog_pars_fragment:bh,gradientmap_pars_fragment:Th,lightmap_pars_fragment:Eh,lights_lambert_fragment:Ah,lights_lambert_pars_fragment:wh,lights_pars_begin:Ch,lights_toon_fragment:Ph,lights_toon_pars_fragment:Ih,lights_phong_fragment:Lh,lights_phong_pars_fragment:Dh,lights_physical_fragment:Uh,lights_physical_pars_fragment:Nh,lights_fragment_begin:Fh,lights_fragment_maps:Oh,lights_fragment_end:Bh,lightprobes_pars_fragment:zh,logdepthbuf_fragment:Vh,logdepthbuf_pars_fragment:kh,logdepthbuf_pars_vertex:Gh,logdepthbuf_vertex:Hh,map_fragment:Wh,map_pars_fragment:Xh,map_particle_fragment:qh,map_particle_pars_fragment:Yh,metalnessmap_fragment:Zh,metalnessmap_pars_fragment:Jh,morphinstance_vertex:$h,morphcolor_vertex:Kh,morphnormal_vertex:Qh,morphtarget_pars_vertex:jh,morphtarget_vertex:eu,normal_fragment_begin:tu,normal_fragment_maps:nu,normal_pars_fragment:iu,normal_pars_vertex:su,normal_vertex:ru,normalmap_pars_fragment:au,clearcoat_normal_fragment_begin:ou,clearcoat_normal_fragment_maps:lu,clearcoat_pars_fragment:cu,iridescence_pars_fragment:hu,opaque_fragment:uu,packing:du,premultiplied_alpha_fragment:fu,project_vertex:pu,dithering_fragment:mu,dithering_pars_fragment:gu,roughnessmap_fragment:_u,roughnessmap_pars_fragment:xu,shadowmap_pars_fragment:vu,shadowmap_pars_vertex:yu,shadowmap_vertex:Mu,shadowmask_pars_fragment:Su,skinbase_vertex:bu,skinning_pars_vertex:Tu,skinning_vertex:Eu,skinnormal_vertex:Au,specularmap_fragment:wu,specularmap_pars_fragment:Cu,tonemapping_fragment:Ru,tonemapping_pars_fragment:Pu,transmission_fragment:Iu,transmission_pars_fragment:Lu,uv_pars_fragment:Du,uv_pars_vertex:Uu,uv_vertex:Nu,worldpos_vertex:Fu,background_vert:Ou,background_frag:Bu,backgroundCube_vert:zu,backgroundCube_frag:Vu,cube_vert:ku,cube_frag:Gu,depth_vert:Hu,depth_frag:Wu,distance_vert:Xu,distance_frag:qu,equirect_vert:Yu,equirect_frag:Zu,linedashed_vert:Ju,linedashed_frag:$u,meshbasic_vert:Ku,meshbasic_frag:Qu,meshlambert_vert:ju,meshlambert_frag:ed,meshmatcap_vert:td,meshmatcap_frag:nd,meshnormal_vert:id,meshnormal_frag:sd,meshphong_vert:rd,meshphong_frag:ad,meshphysical_vert:od,meshphysical_frag:ld,meshtoon_vert:cd,meshtoon_frag:hd,points_vert:ud,points_frag:dd,shadow_vert:fd,shadow_frag:pd,sprite_vert:md,sprite_frag:gd},he={common:{diffuse:{value:new Le(16777215)},opacity:{value:1},map:{value:null},mapTransform:{value:new Ie},alphaMap:{value:null},alphaMapTransform:{value:new Ie},alphaTest:{value:0}},specularmap:{specularMap:{value:null},specularMapTransform:{value:new Ie}},envmap:{envMap:{value:null},envMapRotation:{value:new Ie},reflectivity:{value:1},ior:{value:1.5},refractionRatio:{value:.98},dfgLUT:{value:null}},aomap:{aoMap:{value:null},aoMapIntensity:{value:1},aoMapTransform:{value:new Ie}},lightmap:{lightMap:{value:null},lightMapIntensity:{value:1},lightMapTransform:{value:new Ie}},bumpmap:{bumpMap:{value:null},bumpMapTransform:{value:new Ie},bumpScale:{value:1}},normalmap:{normalMap:{value:null},normalMapTransform:{value:new Ie},normalScale:{value:new Re(1,1)}},displacementmap:{displacementMap:{value:null},displacementMapTransform:{value:new Ie},displacementScale:{value:1},displacementBias:{value:0}},emissivemap:{emissiveMap:{value:null},emissiveMapTransform:{value:new Ie}},metalnessmap:{metalnessMap:{value:null},metalnessMapTransform:{value:new Ie}},roughnessmap:{roughnessMap:{value:null},roughnessMapTransform:{value:new Ie}},gradientmap:{gradientMap:{value:null}},fog:{fogDensity:{value:25e-5},fogNear:{value:1},fogFar:{value:2e3},fogColor:{value:new Le(16777215)}},lights:{ambientLightColor:{value:[]},lightProbe:{value:[]},directionalLights:{value:[],properties:{direction:{},color:{}}},directionalLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{}}},directionalShadowMatrix:{value:[]},spotLights:{value:[],properties:{color:{},position:{},direction:{},distance:{},coneCos:{},penumbraCos:{},decay:{}}},spotLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{}}},spotLightMap:{value:[]},spotLightMatrix:{value:[]},pointLights:{value:[],properties:{color:{},position:{},decay:{},distance:{}}},pointLightShadows:{value:[],properties:{shadowIntensity:1,shadowBias:{},shadowNormalBias:{},shadowRadius:{},shadowMapSize:{},shadowCameraNear:{},shadowCameraFar:{}}},pointShadowMatrix:{value:[]},hemisphereLights:{value:[],properties:{direction:{},skyColor:{},groundColor:{}}},rectAreaLights:{value:[],properties:{color:{},position:{},width:{},height:{}}},ltc_1:{value:null},ltc_2:{value:null},probesSH:{value:null},probesMin:{value:new N},probesMax:{value:new N},probesResolution:{value:new N}},points:{diffuse:{value:new Le(16777215)},opacity:{value:1},size:{value:1},scale:{value:1},map:{value:null},alphaMap:{value:null},alphaMapTransform:{value:new Ie},alphaTest:{value:0},uvTransform:{value:new Ie}},sprite:{diffuse:{value:new Le(16777215)},opacity:{value:1},center:{value:new Re(.5,.5)},rotation:{value:0},map:{value:null},mapTransform:{value:new Ie},alphaMap:{value:null},alphaMapTransform:{value:new Ie},alphaTest:{value:0}}},gn={basic:{uniforms:Lt([he.common,he.specularmap,he.envmap,he.aomap,he.lightmap,he.fog]),vertexShader:Fe.meshbasic_vert,fragmentShader:Fe.meshbasic_frag},lambert:{uniforms:Lt([he.common,he.specularmap,he.envmap,he.aomap,he.lightmap,he.emissivemap,he.bumpmap,he.normalmap,he.displacementmap,he.fog,he.lights,{emissive:{value:new Le(0)},envMapIntensity:{value:1}}]),vertexShader:Fe.meshlambert_vert,fragmentShader:Fe.meshlambert_frag},phong:{uniforms:Lt([he.common,he.specularmap,he.envmap,he.aomap,he.lightmap,he.emissivemap,he.bumpmap,he.normalmap,he.displacementmap,he.fog,he.lights,{emissive:{value:new Le(0)},specular:{value:new Le(1118481)},shininess:{value:30},envMapIntensity:{value:1}}]),vertexShader:Fe.meshphong_vert,fragmentShader:Fe.meshphong_frag},standard:{uniforms:Lt([he.common,he.envmap,he.aomap,he.lightmap,he.emissivemap,he.bumpmap,he.normalmap,he.displacementmap,he.roughnessmap,he.metalnessmap,he.fog,he.lights,{emissive:{value:new Le(0)},roughness:{value:1},metalness:{value:0},envMapIntensity:{value:1}}]),vertexShader:Fe.meshphysical_vert,fragmentShader:Fe.meshphysical_frag},toon:{uniforms:Lt([he.common,he.aomap,he.lightmap,he.emissivemap,he.bumpmap,he.normalmap,he.displacementmap,he.gradientmap,he.fog,he.lights,{emissive:{value:new Le(0)}}]),vertexShader:Fe.meshtoon_vert,fragmentShader:Fe.meshtoon_frag},matcap:{uniforms:Lt([he.common,he.bumpmap,he.normalmap,he.displacementmap,he.fog,{matcap:{value:null}}]),vertexShader:Fe.meshmatcap_vert,fragmentShader:Fe.meshmatcap_frag},points:{uniforms:Lt([he.points,he.fog]),vertexShader:Fe.points_vert,fragmentShader:Fe.points_frag},dashed:{uniforms:Lt([he.common,he.fog,{scale:{value:1},dashSize:{value:1},totalSize:{value:2}}]),vertexShader:Fe.linedashed_vert,fragmentShader:Fe.linedashed_frag},depth:{uniforms:Lt([he.common,he.displacementmap]),vertexShader:Fe.depth_vert,fragmentShader:Fe.depth_frag},normal:{uniforms:Lt([he.common,he.bumpmap,he.normalmap,he.displacementmap,{opacity:{value:1}}]),vertexShader:Fe.meshnormal_vert,fragmentShader:Fe.meshnormal_frag},sprite:{uniforms:Lt([he.sprite,he.fog]),vertexShader:Fe.sprite_vert,fragmentShader:Fe.sprite_frag},background:{uniforms:{uvTransform:{value:new Ie},t2D:{value:null},backgroundIntensity:{value:1}},vertexShader:Fe.background_vert,fragmentShader:Fe.background_frag},backgroundCube:{uniforms:{envMap:{value:null},backgroundBlurriness:{value:0},backgroundIntensity:{value:1},backgroundRotation:{value:new Ie}},vertexShader:Fe.backgroundCube_vert,fragmentShader:Fe.backgroundCube_frag},cube:{uniforms:{tCube:{value:null},tFlip:{value:-1},opacity:{value:1}},vertexShader:Fe.cube_vert,fragmentShader:Fe.cube_frag},equirect:{uniforms:{tEquirect:{value:null}},vertexShader:Fe.equirect_vert,fragmentShader:Fe.equirect_frag},distance:{uniforms:Lt([he.common,he.displacementmap,{referencePosition:{value:new N},nearDistance:{value:1},farDistance:{value:1e3}}]),vertexShader:Fe.distance_vert,fragmentShader:Fe.distance_frag},shadow:{uniforms:Lt([he.lights,he.fog,{color:{value:new Le(0)},opacity:{value:1}}]),vertexShader:Fe.shadow_vert,fragmentShader:Fe.shadow_frag}};gn.physical={uniforms:Lt([gn.standard.uniforms,{clearcoat:{value:0},clearcoatMap:{value:null},clearcoatMapTransform:{value:new Ie},clearcoatNormalMap:{value:null},clearcoatNormalMapTransform:{value:new Ie},clearcoatNormalScale:{value:new Re(1,1)},clearcoatRoughness:{value:0},clearcoatRoughnessMap:{value:null},clearcoatRoughnessMapTransform:{value:new Ie},dispersion:{value:0},iridescence:{value:0},iridescenceMap:{value:null},iridescenceMapTransform:{value:new Ie},iridescenceIOR:{value:1.3},iridescenceThicknessMinimum:{value:100},iridescenceThicknessMaximum:{value:400},iridescenceThicknessMap:{value:null},iridescenceThicknessMapTransform:{value:new Ie},sheen:{value:0},sheenColor:{value:new Le(0)},sheenColorMap:{value:null},sheenColorMapTransform:{value:new Ie},sheenRoughness:{value:1},sheenRoughnessMap:{value:null},sheenRoughnessMapTransform:{value:new Ie},transmission:{value:0},transmissionMap:{value:null},transmissionMapTransform:{value:new Ie},transmissionSamplerSize:{value:new Re},transmissionSamplerMap:{value:null},thickness:{value:0},thicknessMap:{value:null},thicknessMapTransform:{value:new Ie},attenuationDistance:{value:0},attenuationColor:{value:new Le(0)},specularColor:{value:new Le(1,1,1)},specularColorMap:{value:null},specularColorMapTransform:{value:new Ie},specularIntensity:{value:1},specularIntensityMap:{value:null},specularIntensityMapTransform:{value:new Ie},anisotropyVector:{value:new Re},anisotropyMap:{value:null},anisotropyMapTransform:{value:new Ie}}]),vertexShader:Fe.meshphysical_vert,fragmentShader:Fe.meshphysical_frag};var v0={r:0,b:0,g:0},_d=new at,kl=new Ie;kl.set(-1,0,0,0,1,0,0,0,1);function xd(i,e,t,n,s,r){let a=new Le(0),o=s===!0?0:1,c,l,u=null,f=0,h=null;function g(A){let C=A.isScene===!0?A.background:null;if(C&&C.isTexture){let y=A.backgroundBlurriness>0;C=e.get(C,y)}return C}function _(A){let C=!1,y=g(A);y===null?m(a,o):y&&y.isColor&&(m(y,1),C=!0);let E=i.xr.getEnvironmentBlendMode();E==="additive"?t.buffers.color.setClear(0,0,0,1,r):E==="alpha-blend"&&t.buffers.color.setClear(0,0,0,0,r),(i.autoClear||C)&&(t.buffers.depth.setTest(!0),t.buffers.depth.setMask(!0),t.buffers.color.setMask(!0),i.clear(i.autoClearColor,i.autoClearDepth,i.autoClearStencil))}function M(A,C){let y=g(C);y&&(y.isCubeTexture||y.mapping===ps)?(l===void 0&&(l=new Et(new Ri(1,1,1),new ut({name:"BackgroundCubeMaterial",uniforms:ai(gn.backgroundCube.uniforms),vertexShader:gn.backgroundCube.vertexShader,fragmentShader:gn.backgroundCube.fragmentShader,side:Nt,depthTest:!1,depthWrite:!1,fog:!1,allowOverride:!1})),l.geometry.deleteAttribute("normal"),l.geometry.deleteAttribute("uv"),l.onBeforeRender=function(E,b,w){this.matrixWorld.copyPosition(w.matrixWorld)},Object.defineProperty(l.material,"envMap",{get:function(){return this.uniforms.envMap.value}}),n.update(l)),l.material.uniforms.envMap.value=y,l.material.uniforms.backgroundBlurriness.value=C.backgroundBlurriness,l.material.uniforms.backgroundIntensity.value=C.backgroundIntensity,l.material.uniforms.backgroundRotation.value.setFromMatrix4(_d.makeRotationFromEuler(C.backgroundRotation)).transpose(),y.isCubeTexture&&y.isRenderTargetTexture===!1&&l.material.uniforms.backgroundRotation.value.premultiply(kl),l.material.toneMapped=ze.getTransfer(y.colorSpace)!==qe,(u!==y||f!==y.version||h!==i.toneMapping)&&(l.material.needsUpdate=!0,u=y,f=y.version,h=i.toneMapping),l.layers.enableAll(),A.unshift(l,l.geometry,l.material,0,0,null)):y&&y.isTexture&&(c===void 0&&(c=new Et(new as(2,2),new ut({name:"BackgroundMaterial",uniforms:ai(gn.background.uniforms),vertexShader:gn.background.vertexShader,fragmentShader:gn.background.fragmentShader,side:bn,depthTest:!1,depthWrite:!1,fog:!1,allowOverride:!1})),c.geometry.deleteAttribute("normal"),Object.defineProperty(c.material,"map",{get:function(){return this.uniforms.t2D.value}}),n.update(c)),c.material.uniforms.t2D.value=y,c.material.uniforms.backgroundIntensity.value=C.backgroundIntensity,c.material.toneMapped=ze.getTransfer(y.colorSpace)!==qe,y.matrixAutoUpdate===!0&&y.updateMatrix(),c.material.uniforms.uvTransform.value.copy(y.matrix),(u!==y||f!==y.version||h!==i.toneMapping)&&(c.material.needsUpdate=!0,u=y,f=y.version,h=i.toneMapping),c.layers.enableAll(),A.unshift(c,c.geometry,c.material,0,0,null))}function m(A,C){A.getRGB(v0,La(i)),t.buffers.color.setClear(v0.r,v0.g,v0.b,C,r)}function d(){l!==void 0&&(l.geometry.dispose(),l.material.dispose(),l=void 0),c!==void 0&&(c.geometry.dispose(),c.material.dispose(),c=void 0)}return{getClearColor:function(){return a},setClearColor:function(A,C=1){a.set(A),o=C,m(a,o)},getClearAlpha:function(){return o},setClearAlpha:function(A){o=A,m(a,o)},render:_,addToRenderList:M,dispose:d}}function vd(i,e){let t=i.getParameter(i.MAX_VERTEX_ATTRIBS),n={},s=h(null),r=s,a=!1;function o(R,F,Y,Z,z){let X=!1,H=f(R,Z,Y,F);r!==H&&(r=H,l(r.object)),X=g(R,Z,Y,z),X&&_(R,Z,Y,z),z!==null&&e.update(z,i.ELEMENT_ARRAY_BUFFER),(X||a)&&(a=!1,y(R,F,Y,Z),z!==null&&i.bindBuffer(i.ELEMENT_ARRAY_BUFFER,e.get(z).buffer))}function c(){return i.createVertexArray()}function l(R){return i.bindVertexArray(R)}function u(R){return i.deleteVertexArray(R)}function f(R,F,Y,Z){let z=Z.wireframe===!0,X=n[F.id];X===void 0&&(X={},n[F.id]=X);let H=R.isInstancedMesh===!0?R.id:0,O=X[H];O===void 0&&(O={},X[H]=O);let Q=O[Y.id];Q===void 0&&(Q={},O[Y.id]=Q);let te=Q[z];return te===void 0&&(te=h(c()),Q[z]=te),te}function h(R){let F=[],Y=[],Z=[];for(let z=0;z<t;z++)F[z]=0,Y[z]=0,Z[z]=0;return{geometry:null,program:null,wireframe:!1,newAttributes:F,enabledAttributes:Y,attributeDivisors:Z,object:R,attributes:{},index:null}}function g(R,F,Y,Z){let z=r.attributes,X=F.attributes,H=0,O=Y.getAttributes();for(let Q in O)if(O[Q].location>=0){let de=z[Q],me=X[Q];if(me===void 0&&(Q==="instanceMatrix"&&R.instanceMatrix&&(me=R.instanceMatrix),Q==="instanceColor"&&R.instanceColor&&(me=R.instanceColor)),de===void 0||de.attribute!==me||me&&de.data!==me.data)return!0;H++}return r.attributesNum!==H||r.index!==Z}function _(R,F,Y,Z){let z={},X=F.attributes,H=0,O=Y.getAttributes();for(let Q in O)if(O[Q].location>=0){let de=X[Q];de===void 0&&(Q==="instanceMatrix"&&R.instanceMatrix&&(de=R.instanceMatrix),Q==="instanceColor"&&R.instanceColor&&(de=R.instanceColor));let me={};me.attribute=de,de&&de.data&&(me.data=de.data),z[Q]=me,H++}r.attributes=z,r.attributesNum=H,r.index=Z}function M(){let R=r.newAttributes;for(let F=0,Y=R.length;F<Y;F++)R[F]=0}function m(R){d(R,0)}function d(R,F){let Y=r.newAttributes,Z=r.enabledAttributes,z=r.attributeDivisors;Y[R]=1,Z[R]===0&&(i.enableVertexAttribArray(R),Z[R]=1),z[R]!==F&&(i.vertexAttribDivisor(R,F),z[R]=F)}function A(){let R=r.newAttributes,F=r.enabledAttributes;for(let Y=0,Z=F.length;Y<Z;Y++)F[Y]!==R[Y]&&(i.disableVertexAttribArray(Y),F[Y]=0)}function C(R,F,Y,Z,z,X,H){H===!0?i.vertexAttribIPointer(R,F,Y,z,X):i.vertexAttribPointer(R,F,Y,Z,z,X)}function y(R,F,Y,Z){M();let z=Z.attributes,X=Y.getAttributes(),H=F.defaultAttributeValues;for(let O in X){let Q=X[O];if(Q.location>=0){let te=z[O];if(te===void 0&&(O==="instanceMatrix"&&R.instanceMatrix&&(te=R.instanceMatrix),O==="instanceColor"&&R.instanceColor&&(te=R.instanceColor)),te!==void 0){let de=te.normalized,me=te.itemSize,He=e.get(te);if(He===void 0)continue;let nt=He.buffer,We=He.type,K=He.bytesPerElement,se=We===i.INT||We===i.UNSIGNED_INT||te.gpuType===Nr;if(te.isInterleavedBufferAttribute){let ee=te.data,Pe=ee.stride,De=te.offset;if(ee.isInstancedInterleavedBuffer){for(let Ee=0;Ee<Q.locationSize;Ee++)d(Q.location+Ee,ee.meshPerAttribute);R.isInstancedMesh!==!0&&Z._maxInstanceCount===void 0&&(Z._maxInstanceCount=ee.meshPerAttribute*ee.count)}else for(let Ee=0;Ee<Q.locationSize;Ee++)m(Q.location+Ee);i.bindBuffer(i.ARRAY_BUFFER,nt);for(let Ee=0;Ee<Q.locationSize;Ee++)C(Q.location+Ee,me/Q.locationSize,We,de,Pe*K,(De+me/Q.locationSize*Ee)*K,se)}else{if(te.isInstancedBufferAttribute){for(let ee=0;ee<Q.locationSize;ee++)d(Q.location+ee,te.meshPerAttribute);R.isInstancedMesh!==!0&&Z._maxInstanceCount===void 0&&(Z._maxInstanceCount=te.meshPerAttribute*te.count)}else for(let ee=0;ee<Q.locationSize;ee++)m(Q.location+ee);i.bindBuffer(i.ARRAY_BUFFER,nt);for(let ee=0;ee<Q.locationSize;ee++)C(Q.location+ee,me/Q.locationSize,We,de,me*K,me/Q.locationSize*ee*K,se)}}else if(H!==void 0){let de=H[O];if(de!==void 0)switch(de.length){case 2:i.vertexAttrib2fv(Q.location,de);break;case 3:i.vertexAttrib3fv(Q.location,de);break;case 4:i.vertexAttrib4fv(Q.location,de);break;default:i.vertexAttrib1fv(Q.location,de)}}}}A()}function E(){T();for(let R in n){let F=n[R];for(let Y in F){let Z=F[Y];for(let z in Z){let X=Z[z];for(let H in X)u(X[H].object),delete X[H];delete Z[z]}}delete n[R]}}function b(R){if(n[R.id]===void 0)return;let F=n[R.id];for(let Y in F){let Z=F[Y];for(let z in Z){let X=Z[z];for(let H in X)u(X[H].object),delete X[H];delete Z[z]}}delete n[R.id]}function w(R){for(let F in n){let Y=n[F];for(let Z in Y){let z=Y[Z];if(z[R.id]===void 0)continue;let X=z[R.id];for(let H in X)u(X[H].object),delete X[H];delete z[R.id]}}}function x(R){for(let F in n){let Y=n[F],Z=R.isInstancedMesh===!0?R.id:0,z=Y[Z];if(z!==void 0){for(let X in z){let H=z[X];for(let O in H)u(H[O].object),delete H[O];delete z[X]}delete Y[Z],Object.keys(Y).length===0&&delete n[F]}}}function T(){I(),a=!0,r!==s&&(r=s,l(r.object))}function I(){s.geometry=null,s.program=null,s.wireframe=!1}return{setup:o,reset:T,resetDefaultState:I,dispose:E,releaseStatesOfGeometry:b,releaseStatesOfObject:x,releaseStatesOfProgram:w,initAttributes:M,enableAttribute:m,disableUnusedAttributes:A}}function yd(i,e,t){let n;function s(c){n=c}function r(c,l){i.drawArrays(n,c,l),t.update(l,n,1)}function a(c,l,u){u!==0&&(i.drawArraysInstanced(n,c,l,u),t.update(l,n,u))}function o(c,l,u){if(u===0)return;e.get("WEBGL_multi_draw").multiDrawArraysWEBGL(n,c,0,l,0,u);let h=0;for(let g=0;g<u;g++)h+=l[g];t.update(h,n,1)}this.setMode=s,this.render=r,this.renderInstances=a,this.renderMultiDraw=o}function Md(i,e,t,n){let s;function r(){if(s!==void 0)return s;if(e.has("EXT_texture_filter_anisotropic")===!0){let w=e.get("EXT_texture_filter_anisotropic");s=i.getParameter(w.MAX_TEXTURE_MAX_ANISOTROPY_EXT)}else s=0;return s}function a(w){return!(w!==Zt&&n.convert(w)!==i.getParameter(i.IMPLEMENTATION_COLOR_READ_FORMAT))}function o(w){let x=w===It&&(e.has("EXT_color_buffer_half_float")||e.has("EXT_color_buffer_float"));return!(w!==Ht&&n.convert(w)!==i.getParameter(i.IMPLEMENTATION_COLOR_READ_TYPE)&&w!==tn&&!x)}function c(w){if(w==="highp"){if(i.getShaderPrecisionFormat(i.VERTEX_SHADER,i.HIGH_FLOAT).precision>0&&i.getShaderPrecisionFormat(i.FRAGMENT_SHADER,i.HIGH_FLOAT).precision>0)return"highp";w="mediump"}return w==="mediump"&&i.getShaderPrecisionFormat(i.VERTEX_SHADER,i.MEDIUM_FLOAT).precision>0&&i.getShaderPrecisionFormat(i.FRAGMENT_SHADER,i.MEDIUM_FLOAT).precision>0?"mediump":"lowp"}let l=t.precision!==void 0?t.precision:"highp",u=c(l);u!==l&&(we("WebGLRenderer:",l,"not supported, using",u,"instead."),l=u);let f=t.logarithmicDepthBuffer===!0,h=t.reversedDepthBuffer===!0&&e.has("EXT_clip_control");t.reversedDepthBuffer===!0&&h===!1&&we("WebGLRenderer: Unable to use reversed depth buffer due to missing EXT_clip_control extension. Fallback to default depth buffer.");let g=i.getParameter(i.MAX_TEXTURE_IMAGE_UNITS),_=i.getParameter(i.MAX_VERTEX_TEXTURE_IMAGE_UNITS),M=i.getParameter(i.MAX_TEXTURE_SIZE),m=i.getParameter(i.MAX_CUBE_MAP_TEXTURE_SIZE),d=i.getParameter(i.MAX_VERTEX_ATTRIBS),A=i.getParameter(i.MAX_VERTEX_UNIFORM_VECTORS),C=i.getParameter(i.MAX_VARYING_VECTORS),y=i.getParameter(i.MAX_FRAGMENT_UNIFORM_VECTORS),E=i.getParameter(i.MAX_SAMPLES),b=i.getParameter(i.SAMPLES);return{isWebGL2:!0,getMaxAnisotropy:r,getMaxPrecision:c,textureFormatReadable:a,textureTypeReadable:o,precision:l,logarithmicDepthBuffer:f,reversedDepthBuffer:h,maxTextures:g,maxVertexTextures:_,maxTextureSize:M,maxCubemapSize:m,maxAttributes:d,maxVertexUniforms:A,maxVaryings:C,maxFragmentUniforms:y,maxSamples:E,samples:b}}function Sd(i){let e=this,t=null,n=0,s=!1,r=!1,a=new ln,o=new Ie,c={value:null,needsUpdate:!1};this.uniform=c,this.numPlanes=0,this.numIntersection=0,this.init=function(f,h){let g=f.length!==0||h||n!==0||s;return s=h,n=f.length,g},this.beginShadows=function(){r=!0,u(null)},this.endShadows=function(){r=!1},this.setGlobalState=function(f,h){t=u(f,h,0)},this.setState=function(f,h,g){let _=f.clippingPlanes,M=f.clipIntersection,m=f.clipShadows,d=i.get(f);if(!s||_===null||_.length===0||r&&!m)r?u(null):l();else{let A=r?0:n,C=A*4,y=d.clippingState||null;c.value=y,y=u(_,h,C,g);for(let E=0;E!==C;++E)y[E]=t[E];d.clippingState=y,this.numIntersection=M?this.numPlanes:0,this.numPlanes+=A}};function l(){c.value!==t&&(c.value=t,c.needsUpdate=n>0),e.numPlanes=n,e.numIntersection=0}function u(f,h,g,_){let M=f!==null?f.length:0,m=null;if(M!==0){if(m=c.value,_!==!0||m===null){let d=g+M*4,A=h.matrixWorldInverse;o.getNormalMatrix(A),(m===null||m.length<d)&&(m=new Float32Array(d));for(let C=0,y=g;C!==M;++C,y+=4)a.copy(f[C]).applyMatrix4(A,o),a.normal.toArray(m,y),m[y+3]=a.constant}c.value=m,c.needsUpdate=!0}return e.numPlanes=M,e.numIntersection=0,m}}var Zn=4,xl=[.125,.215,.35,.446,.526,.582],li=20,bd=256,bs=new si,vl=new Le,ka=null,Ga=0,Ha=0,Wa=!1,Td=new N,M0=class{constructor(e){this._renderer=e,this._pingPongRenderTarget=null,this._lodMax=0,this._cubeSize=0,this._sizeLods=[],this._sigmas=[],this._lodMeshes=[],this._backgroundBox=null,this._cubemapMaterial=null,this._equirectMaterial=null,this._blurMaterial=null,this._ggxMaterial=null}fromScene(e,t=0,n=.1,s=100,r={}){let{size:a=256,position:o=Td}=r;ka=this._renderer.getRenderTarget(),Ga=this._renderer.getActiveCubeFace(),Ha=this._renderer.getActiveMipmapLevel(),Wa=this._renderer.xr.enabled,this._renderer.xr.enabled=!1,this._setSize(a);let c=this._allocateTargets();return c.depthBuffer=!0,this._sceneToCubeUV(e,n,s,c,o),t>0&&this._blur(c,0,0,t),this._applyPMREM(c),this._cleanup(c),c}fromEquirectangular(e,t=null){return this._fromTexture(e,t)}fromCubemap(e,t=null){return this._fromTexture(e,t)}compileCubemapShader(){this._cubemapMaterial===null&&(this._cubemapMaterial=Sl(),this._compileMaterial(this._cubemapMaterial))}compileEquirectangularShader(){this._equirectMaterial===null&&(this._equirectMaterial=Ml(),this._compileMaterial(this._equirectMaterial))}dispose(){this._dispose(),this._cubemapMaterial!==null&&this._cubemapMaterial.dispose(),this._equirectMaterial!==null&&this._equirectMaterial.dispose(),this._backgroundBox!==null&&(this._backgroundBox.geometry.dispose(),this._backgroundBox.material.dispose())}_setSize(e){this._lodMax=Math.floor(Math.log2(e)),this._cubeSize=Math.pow(2,this._lodMax)}_dispose(){this._blurMaterial!==null&&this._blurMaterial.dispose(),this._ggxMaterial!==null&&this._ggxMaterial.dispose(),this._pingPongRenderTarget!==null&&this._pingPongRenderTarget.dispose();for(let e=0;e<this._lodMeshes.length;e++)this._lodMeshes[e].geometry.dispose()}_cleanup(e){this._renderer.setRenderTarget(ka,Ga,Ha),this._renderer.xr.enabled=Wa,e.scissorTest=!1,Di(e,0,0,e.width,e.height)}_fromTexture(e,t){e.mapping===Wn||e.mapping===ri?this._setSize(e.image.length===0?16:e.image[0].width||e.image[0].image.width):this._setSize(e.image.width/4),ka=this._renderer.getRenderTarget(),Ga=this._renderer.getActiveCubeFace(),Ha=this._renderer.getActiveMipmapLevel(),Wa=this._renderer.xr.enabled,this._renderer.xr.enabled=!1;let n=t||this._allocateTargets();return this._textureToCubeUV(e,n),this._applyPMREM(n),this._cleanup(n),n}_allocateTargets(){let e=3*Math.max(this._cubeSize,112),t=4*this._cubeSize,n={magFilter:bt,minFilter:bt,generateMipmaps:!1,type:It,format:Zt,colorSpace:Xi,depthBuffer:!1},s=yl(e,t,n);if(this._pingPongRenderTarget===null||this._pingPongRenderTarget.width!==e||this._pingPongRenderTarget.height!==t){this._pingPongRenderTarget!==null&&this._dispose(),this._pingPongRenderTarget=yl(e,t,n);let{_lodMax:r}=this;({lodMeshes:this._lodMeshes,sizeLods:this._sizeLods,sigmas:this._sigmas}=Ed(r)),this._blurMaterial=wd(r,e,t),this._ggxMaterial=Ad(r,e,t)}return s}_compileMaterial(e){let t=new Et(new Tt,e);this._renderer.compile(t,bs)}_sceneToCubeUV(e,t,n,s,r){let c=new Rt(90,1,t,n),l=[1,-1,1,1,1,1],u=[1,1,1,-1,-1,-1],f=this._renderer,h=f.autoClear,g=f.toneMapping;f.getClearColor(vl),f.toneMapping=jt,f.autoClear=!1,f.state.buffers.depth.getReversed()&&(f.setRenderTarget(s),f.clearDepth(),f.setRenderTarget(null)),this._backgroundBox===null&&(this._backgroundBox=new Et(new Ri,new pn({name:"PMREM.Background",side:Nt,depthWrite:!1,depthTest:!1})));let M=this._backgroundBox,m=M.material,d=!1,A=e.background;A?A.isColor&&(m.color.copy(A),e.background=null,d=!0):(m.color.copy(vl),d=!0);for(let C=0;C<6;C++){let y=C%3;y===0?(c.up.set(0,l[C],0),c.position.set(r.x,r.y,r.z),c.lookAt(r.x+u[C],r.y,r.z)):y===1?(c.up.set(0,0,l[C]),c.position.set(r.x,r.y,r.z),c.lookAt(r.x,r.y+u[C],r.z)):(c.up.set(0,l[C],0),c.position.set(r.x,r.y,r.z),c.lookAt(r.x,r.y,r.z+u[C]));let E=this._cubeSize;Di(s,y*E,C>2?E:0,E,E),f.setRenderTarget(s),d&&f.render(M,c),f.render(e,c)}f.toneMapping=g,f.autoClear=h,e.background=A}_textureToCubeUV(e,t){let n=this._renderer,s=e.mapping===Wn||e.mapping===ri;s?(this._cubemapMaterial===null&&(this._cubemapMaterial=Sl()),this._cubemapMaterial.uniforms.flipEnvMap.value=e.isRenderTargetTexture===!1?-1:1):this._equirectMaterial===null&&(this._equirectMaterial=Ml());let r=s?this._cubemapMaterial:this._equirectMaterial,a=this._lodMeshes[0];a.material=r;let o=r.uniforms;o.envMap.value=e;let c=this._cubeSize;Di(t,0,0,3*c,2*c),n.setRenderTarget(t),n.render(a,bs)}_applyPMREM(e){let t=this._renderer,n=t.autoClear;t.autoClear=!1;let s=this._lodMeshes.length;for(let r=1;r<s;r++)this._applyGGXFilter(e,r-1,r);t.autoClear=n}_applyGGXFilter(e,t,n){let s=this._renderer,r=this._pingPongRenderTarget,a=this._ggxMaterial,o=this._lodMeshes[n];o.material=a;let c=a.uniforms,l=n/(this._lodMeshes.length-1),u=t/(this._lodMeshes.length-1),f=Math.sqrt(l*l-u*u),h=0+l*1.25,g=f*h,{_lodMax:_}=this,M=this._sizeLods[n],m=3*M*(n>_-Zn?n-_+Zn:0),d=4*(this._cubeSize-M);c.envMap.value=e.texture,c.roughness.value=g,c.mipInt.value=_-t,Di(r,m,d,3*M,2*M),s.setRenderTarget(r),s.render(o,bs),c.envMap.value=r.texture,c.roughness.value=0,c.mipInt.value=_-n,Di(e,m,d,3*M,2*M),s.setRenderTarget(e),s.render(o,bs)}_blur(e,t,n,s,r){let a=this._pingPongRenderTarget;this._halfBlur(e,a,t,n,s,"latitudinal",r),this._halfBlur(a,e,n,n,s,"longitudinal",r)}_halfBlur(e,t,n,s,r,a,o){let c=this._renderer,l=this._blurMaterial;a!=="latitudinal"&&a!=="longitudinal"&&Ce("blur direction must be either latitudinal or longitudinal!");let u=3,f=this._lodMeshes[s];f.material=l;let h=l.uniforms,g=this._sizeLods[n]-1,_=isFinite(r)?Math.PI/(2*g):2*Math.PI/(2*li-1),M=r/_,m=isFinite(r)?1+Math.floor(u*M):li;m>li&&we(`sigmaRadians, ${r}, is too large and will clip, as it requested ${m} samples when the maximum is set to ${li}`);let d=[],A=0;for(let w=0;w<li;++w){let x=w/M,T=Math.exp(-x*x/2);d.push(T),w===0?A+=T:w<m&&(A+=2*T)}for(let w=0;w<d.length;w++)d[w]=d[w]/A;h.envMap.value=e.texture,h.samples.value=m,h.weights.value=d,h.latitudinal.value=a==="latitudinal",o&&(h.poleAxis.value=o);let{_lodMax:C}=this;h.dTheta.value=_,h.mipInt.value=C-n;let y=this._sizeLods[s],E=3*y*(s>C-Zn?s-C+Zn:0),b=4*(this._cubeSize-y);Di(t,E,b,3*y,2*y),c.setRenderTarget(t),c.render(f,bs)}};function Ed(i){let e=[],t=[],n=[],s=i,r=i-Zn+1+xl.length;for(let a=0;a<r;a++){let o=Math.pow(2,s);e.push(o);let c=1/o;a>i-Zn?c=xl[a-i+Zn-1]:a===0&&(c=0),t.push(c);let l=1/(o-2),u=-l,f=1+l,h=[u,u,f,u,f,f,u,u,f,f,u,f],g=6,_=6,M=3,m=2,d=1,A=new Float32Array(M*_*g),C=new Float32Array(m*_*g),y=new Float32Array(d*_*g);for(let b=0;b<g;b++){let w=b%3*2/3-1,x=b>2?0:-1,T=[w,x,0,w+2/3,x,0,w+2/3,x+1,0,w,x,0,w+2/3,x+1,0,w,x+1,0];A.set(T,M*_*b),C.set(h,m*_*b);let I=[b,b,b,b,b,b];y.set(I,d*_*b)}let E=new Tt;E.setAttribute("position",new Pt(A,M)),E.setAttribute("uv",new Pt(C,m)),E.setAttribute("faceIndex",new Pt(y,d)),n.push(new Et(E,null)),s>Zn&&s--}return{lodMeshes:n,sizeLods:e,sigmas:t}}function yl(i,e,t){let n=new gt(i,e,t);return n.texture.mapping=ps,n.texture.name="PMREM.cubeUv",n.scissorTest=!0,n}function Di(i,e,t,n,s){i.viewport.set(e,t,n,s),i.scissor.set(e,t,n,s)}function Ad(i,e,t){return new ut({name:"PMREMGGXConvolution",defines:{GGX_SAMPLES:bd,CUBEUV_TEXEL_WIDTH:1/e,CUBEUV_TEXEL_HEIGHT:1/t,CUBEUV_MAX_MIP:`${i}.0`},uniforms:{envMap:{value:null},roughness:{value:0},mipInt:{value:0}},vertexShader:T0(),fragmentShader:`

			precision highp float;
			precision highp int;

			varying vec3 vOutputDirection;

			uniform sampler2D envMap;
			uniform float roughness;
			uniform float mipInt;

			#define ENVMAP_TYPE_CUBE_UV
			#include <cube_uv_reflection_fragment>

			#define PI 3.14159265359

			// Van der Corput radical inverse
			float radicalInverse_VdC(uint bits) {
				bits = (bits << 16u) | (bits >> 16u);
				bits = ((bits & 0x55555555u) << 1u) | ((bits & 0xAAAAAAAAu) >> 1u);
				bits = ((bits & 0x33333333u) << 2u) | ((bits & 0xCCCCCCCCu) >> 2u);
				bits = ((bits & 0x0F0F0F0Fu) << 4u) | ((bits & 0xF0F0F0F0u) >> 4u);
				bits = ((bits & 0x00FF00FFu) << 8u) | ((bits & 0xFF00FF00u) >> 8u);
				return float(bits) * 2.3283064365386963e-10; // / 0x100000000
			}

			// Hammersley sequence
			vec2 hammersley(uint i, uint N) {
				return vec2(float(i) / float(N), radicalInverse_VdC(i));
			}

			// GGX VNDF importance sampling (Eric Heitz 2018)
			// "Sampling the GGX Distribution of Visible Normals"
			// https://jcgt.org/published/0007/04/01/
			vec3 importanceSampleGGX_VNDF(vec2 Xi, vec3 V, float roughness) {
				float alpha = roughness * roughness;

				// Section 4.1: Orthonormal basis
				vec3 T1 = vec3(1.0, 0.0, 0.0);
				vec3 T2 = cross(V, T1);

				// Section 4.2: Parameterization of projected area
				float r = sqrt(Xi.x);
				float phi = 2.0 * PI * Xi.y;
				float t1 = r * cos(phi);
				float t2 = r * sin(phi);
				float s = 0.5 * (1.0 + V.z);
				t2 = (1.0 - s) * sqrt(1.0 - t1 * t1) + s * t2;

				// Section 4.3: Reprojection onto hemisphere
				vec3 Nh = t1 * T1 + t2 * T2 + sqrt(max(0.0, 1.0 - t1 * t1 - t2 * t2)) * V;

				// Section 3.4: Transform back to ellipsoid configuration
				return normalize(vec3(alpha * Nh.x, alpha * Nh.y, max(0.0, Nh.z)));
			}

			void main() {
				vec3 N = normalize(vOutputDirection);
				vec3 V = N; // Assume view direction equals normal for pre-filtering

				vec3 prefilteredColor = vec3(0.0);
				float totalWeight = 0.0;

				// For very low roughness, just sample the environment directly
				if (roughness < 0.001) {
					gl_FragColor = vec4(bilinearCubeUV(envMap, N, mipInt), 1.0);
					return;
				}

				// Tangent space basis for VNDF sampling
				vec3 up = abs(N.z) < 0.999 ? vec3(0.0, 0.0, 1.0) : vec3(1.0, 0.0, 0.0);
				vec3 tangent = normalize(cross(up, N));
				vec3 bitangent = cross(N, tangent);

				for(uint i = 0u; i < uint(GGX_SAMPLES); i++) {
					vec2 Xi = hammersley(i, uint(GGX_SAMPLES));

					// For PMREM, V = N, so in tangent space V is always (0, 0, 1)
					vec3 H_tangent = importanceSampleGGX_VNDF(Xi, vec3(0.0, 0.0, 1.0), roughness);

					// Transform H back to world space
					vec3 H = normalize(tangent * H_tangent.x + bitangent * H_tangent.y + N * H_tangent.z);
					vec3 L = normalize(2.0 * dot(V, H) * H - V);

					float NdotL = max(dot(N, L), 0.0);

					if(NdotL > 0.0) {
						// Sample environment at fixed mip level
						// VNDF importance sampling handles the distribution filtering
						vec3 sampleColor = bilinearCubeUV(envMap, L, mipInt);

						// Weight by NdotL for the split-sum approximation
						// VNDF PDF naturally accounts for the visible microfacet distribution
						prefilteredColor += sampleColor * NdotL;
						totalWeight += NdotL;
					}
				}

				if (totalWeight > 0.0) {
					prefilteredColor = prefilteredColor / totalWeight;
				}

				gl_FragColor = vec4(prefilteredColor, 1.0);
			}
		`,blending:Yt,depthTest:!1,depthWrite:!1})}function wd(i,e,t){let n=new Float32Array(li),s=new N(0,1,0);return new ut({name:"SphericalGaussianBlur",defines:{n:li,CUBEUV_TEXEL_WIDTH:1/e,CUBEUV_TEXEL_HEIGHT:1/t,CUBEUV_MAX_MIP:`${i}.0`},uniforms:{envMap:{value:null},samples:{value:1},weights:{value:n},latitudinal:{value:!1},dTheta:{value:0},mipInt:{value:0},poleAxis:{value:s}},vertexShader:T0(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			varying vec3 vOutputDirection;

			uniform sampler2D envMap;
			uniform int samples;
			uniform float weights[ n ];
			uniform bool latitudinal;
			uniform float dTheta;
			uniform float mipInt;
			uniform vec3 poleAxis;

			#define ENVMAP_TYPE_CUBE_UV
			#include <cube_uv_reflection_fragment>

			vec3 getSample( float theta, vec3 axis ) {

				float cosTheta = cos( theta );
				// Rodrigues' axis-angle rotation
				vec3 sampleDirection = vOutputDirection * cosTheta
					+ cross( axis, vOutputDirection ) * sin( theta )
					+ axis * dot( axis, vOutputDirection ) * ( 1.0 - cosTheta );

				return bilinearCubeUV( envMap, sampleDirection, mipInt );

			}

			void main() {

				vec3 axis = latitudinal ? poleAxis : cross( poleAxis, vOutputDirection );

				if ( all( equal( axis, vec3( 0.0 ) ) ) ) {

					axis = vec3( vOutputDirection.z, 0.0, - vOutputDirection.x );

				}

				axis = normalize( axis );

				gl_FragColor = vec4( 0.0, 0.0, 0.0, 1.0 );
				gl_FragColor.rgb += weights[ 0 ] * getSample( 0.0, axis );

				for ( int i = 1; i < n; i++ ) {

					if ( i >= samples ) {

						break;

					}

					float theta = dTheta * float( i );
					gl_FragColor.rgb += weights[ i ] * getSample( -1.0 * theta, axis );
					gl_FragColor.rgb += weights[ i ] * getSample( theta, axis );

				}

			}
		`,blending:Yt,depthTest:!1,depthWrite:!1})}function Ml(){return new ut({name:"EquirectangularToCubeUV",uniforms:{envMap:{value:null}},vertexShader:T0(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			varying vec3 vOutputDirection;

			uniform sampler2D envMap;

			#include <common>

			void main() {

				vec3 outputDirection = normalize( vOutputDirection );
				vec2 uv = equirectUv( outputDirection );

				gl_FragColor = vec4( texture2D ( envMap, uv ).rgb, 1.0 );

			}
		`,blending:Yt,depthTest:!1,depthWrite:!1})}function Sl(){return new ut({name:"CubemapToCubeUV",uniforms:{envMap:{value:null},flipEnvMap:{value:-1}},vertexShader:T0(),fragmentShader:`

			precision mediump float;
			precision mediump int;

			uniform float flipEnvMap;

			varying vec3 vOutputDirection;

			uniform samplerCube envMap;

			void main() {

				gl_FragColor = textureCube( envMap, vec3( flipEnvMap * vOutputDirection.x, vOutputDirection.yz ) );

			}
		`,blending:Yt,depthTest:!1,depthWrite:!1})}function T0(){return`

		precision mediump float;
		precision mediump int;

		attribute float faceIndex;

		varying vec3 vOutputDirection;

		// RH coordinate system; PMREM face-indexing convention
		vec3 getDirection( vec2 uv, float face ) {

			uv = 2.0 * uv - 1.0;

			vec3 direction = vec3( uv, 1.0 );

			if ( face == 0.0 ) {

				direction = direction.zyx; // ( 1, v, u ) pos x

			} else if ( face == 1.0 ) {

				direction = direction.xzy;
				direction.xz *= -1.0; // ( -u, 1, -v ) pos y

			} else if ( face == 2.0 ) {

				direction.x *= -1.0; // ( -u, v, 1 ) pos z

			} else if ( face == 3.0 ) {

				direction = direction.zyx;
				direction.xz *= -1.0; // ( -1, v, -u ) neg x

			} else if ( face == 4.0 ) {

				direction = direction.xzy;
				direction.xy *= -1.0; // ( -u, -1, v ) neg y

			} else if ( face == 5.0 ) {

				direction.z *= -1.0; // ( u, v, -1 ) neg z

			}

			return direction;

		}

		void main() {

			vOutputDirection = getDirection( uv, faceIndex );
			gl_Position = vec4( position, 1.0 );

		}
	`}var S0=class extends gt{constructor(e=1,t={}){super(e,e,t),this.isWebGLCubeRenderTarget=!0;let n={width:e,height:e,depth:1},s=[n,n,n,n,n,n];this.texture=new is(s),this._setTextureOptions(t),this.texture.isRenderTargetTexture=!0}fromEquirectangularTexture(e,t){this.texture.type=t.type,this.texture.colorSpace=t.colorSpace,this.texture.generateMipmaps=t.generateMipmaps,this.texture.minFilter=t.minFilter,this.texture.magFilter=t.magFilter;let n={uniforms:{tEquirect:{value:null}},vertexShader:`

				varying vec3 vWorldDirection;

				vec3 transformDirection( in vec3 dir, in mat4 matrix ) {

					return normalize( ( matrix * vec4( dir, 0.0 ) ).xyz );

				}

				void main() {

					vWorldDirection = transformDirection( position, modelMatrix );

					#include <begin_vertex>
					#include <project_vertex>

				}
			`,fragmentShader:`

				uniform sampler2D tEquirect;

				varying vec3 vWorldDirection;

				#include <common>

				void main() {

					vec3 direction = normalize( vWorldDirection );

					vec2 sampleUV = equirectUv( direction );

					gl_FragColor = texture2D( tEquirect, sampleUV );

				}
			`},s=new Ri(5,5,5),r=new ut({name:"CubemapFromEquirect",uniforms:ai(n.uniforms),vertexShader:n.vertexShader,fragmentShader:n.fragmentShader,side:Nt,blending:Yt});r.uniforms.tEquirect.value=t;let a=new Et(s,r),o=t.minFilter;return t.minFilter===Xn&&(t.minFilter=bt),new Rr(1,10,this).update(e,a),t.minFilter=o,a.geometry.dispose(),a.material.dispose(),this}clear(e,t=!0,n=!0,s=!0){let r=e.getRenderTarget();for(let a=0;a<6;a++)e.setRenderTarget(this,a),e.clear(t,n,s);e.setRenderTarget(r)}};function Cd(i){let e=new WeakMap,t=new WeakMap,n=null;function s(h,g=!1){return h==null?null:g?a(h):r(h)}function r(h){if(h&&h.isTexture){let g=h.mapping;if(g===Lr||g===Dr)if(e.has(h)){let _=e.get(h).texture;return o(_,h.mapping)}else{let _=h.image;if(_&&_.height>0){let M=new S0(_.height);return M.fromEquirectangularTexture(i,h),e.set(h,M),h.addEventListener("dispose",l),o(M.texture,h.mapping)}else return null}}return h}function a(h){if(h&&h.isTexture){let g=h.mapping,_=g===Lr||g===Dr,M=g===Wn||g===ri;if(_||M){let m=t.get(h),d=m!==void 0?m.texture.pmremVersion:0;if(h.isRenderTargetTexture&&h.pmremVersion!==d)return n===null&&(n=new M0(i)),m=_?n.fromEquirectangular(h,m):n.fromCubemap(h,m),m.texture.pmremVersion=h.pmremVersion,t.set(h,m),m.texture;if(m!==void 0)return m.texture;{let A=h.image;return _&&A&&A.height>0||M&&A&&c(A)?(n===null&&(n=new M0(i)),m=_?n.fromEquirectangular(h):n.fromCubemap(h),m.texture.pmremVersion=h.pmremVersion,t.set(h,m),h.addEventListener("dispose",u),m.texture):null}}}return h}function o(h,g){return g===Lr?h.mapping=Wn:g===Dr&&(h.mapping=ri),h}function c(h){let g=0,_=6;for(let M=0;M<_;M++)h[M]!==void 0&&g++;return g===_}function l(h){let g=h.target;g.removeEventListener("dispose",l);let _=e.get(g);_!==void 0&&(e.delete(g),_.dispose())}function u(h){let g=h.target;g.removeEventListener("dispose",u);let _=t.get(g);_!==void 0&&(t.delete(g),_.dispose())}function f(){e=new WeakMap,t=new WeakMap,n!==null&&(n.dispose(),n=null)}return{get:s,dispose:f}}function Rd(i){let e={};function t(n){if(e[n]!==void 0)return e[n];let s=i.getExtension(n);return e[n]=s,s}return{has:function(n){return t(n)!==null},init:function(){t("EXT_color_buffer_float"),t("WEBGL_clip_cull_distance"),t("OES_texture_float_linear"),t("EXT_color_buffer_half_float"),t("WEBGL_multisampled_render_to_texture"),t("WEBGL_render_shared_exponent")},get:function(n){let s=t(n);return s===null&&ti("WebGLRenderer: "+n+" extension not supported."),s}}}function Pd(i,e,t,n){let s={},r=new WeakMap;function a(f){let h=f.target;h.index!==null&&e.remove(h.index);for(let _ in h.attributes)e.remove(h.attributes[_]);h.removeEventListener("dispose",a),delete s[h.id];let g=r.get(h);g&&(e.remove(g),r.delete(h)),n.releaseStatesOfGeometry(h),h.isInstancedBufferGeometry===!0&&delete h._maxInstanceCount,t.memory.geometries--}function o(f,h){return s[h.id]===!0||(h.addEventListener("dispose",a),s[h.id]=!0,t.memory.geometries++),h}function c(f){let h=f.attributes;for(let g in h)e.update(h[g],i.ARRAY_BUFFER)}function l(f){let h=[],g=f.index,_=f.attributes.position,M=0;if(_===void 0)return;if(g!==null){let A=g.array;M=g.version;for(let C=0,y=A.length;C<y;C+=3){let E=A[C+0],b=A[C+1],w=A[C+2];h.push(E,b,b,w,w,E)}}else{let A=_.array;M=_.version;for(let C=0,y=A.length/3-1;C<y;C+=3){let E=C+0,b=C+1,w=C+2;h.push(E,b,b,w,w,E)}}let m=new(_.count>=65535?ji:Qi)(h,1);m.version=M;let d=r.get(f);d&&e.remove(d),r.set(f,m)}function u(f){let h=r.get(f);if(h){let g=f.index;g!==null&&h.version<g.version&&l(f)}else l(f);return r.get(f)}return{get:o,update:c,getWireframeAttribute:u}}function Id(i,e,t){let n;function s(f){n=f}let r,a;function o(f){r=f.type,a=f.bytesPerElement}function c(f,h){i.drawElements(n,h,r,f*a),t.update(h,n,1)}function l(f,h,g){g!==0&&(i.drawElementsInstanced(n,h,r,f*a,g),t.update(h,n,g))}function u(f,h,g){if(g===0)return;e.get("WEBGL_multi_draw").multiDrawElementsWEBGL(n,h,0,r,f,0,g);let M=0;for(let m=0;m<g;m++)M+=h[m];t.update(M,n,1)}this.setMode=s,this.setIndex=o,this.render=c,this.renderInstances=l,this.renderMultiDraw=u}function Ld(i){let e={geometries:0,textures:0},t={frame:0,calls:0,triangles:0,points:0,lines:0};function n(r,a,o){switch(t.calls++,a){case i.TRIANGLES:t.triangles+=o*(r/3);break;case i.LINES:t.lines+=o*(r/2);break;case i.LINE_STRIP:t.lines+=o*(r-1);break;case i.LINE_LOOP:t.lines+=o*r;break;case i.POINTS:t.points+=o*r;break;default:Ce("WebGLInfo: Unknown draw mode:",a);break}}function s(){t.calls=0,t.triangles=0,t.points=0,t.lines=0}return{memory:e,render:t,programs:null,autoReset:!0,reset:s,update:n}}function Dd(i,e,t){let n=new WeakMap,s=new tt;function r(a,o,c){let l=a.morphTargetInfluences,u=o.morphAttributes.position||o.morphAttributes.normal||o.morphAttributes.color,f=u!==void 0?u.length:0,h=n.get(o);if(h===void 0||h.count!==f){let T=function(){w.dispose(),n.delete(o),o.removeEventListener("dispose",T)};h!==void 0&&h.texture.dispose();let g=o.morphAttributes.position!==void 0,_=o.morphAttributes.normal!==void 0,M=o.morphAttributes.color!==void 0,m=o.morphAttributes.position||[],d=o.morphAttributes.normal||[],A=o.morphAttributes.color||[],C=0;g===!0&&(C=1),_===!0&&(C=2),M===!0&&(C=3);let y=o.attributes.position.count*C,E=1;y>e.maxTextureSize&&(E=Math.ceil(y/e.maxTextureSize),y=e.maxTextureSize);let b=new Float32Array(y*E*4*f),w=new Ji(b,y,E,f);w.type=tn,w.needsUpdate=!0;let x=C*4;for(let I=0;I<f;I++){let R=m[I],F=d[I],Y=A[I],Z=y*E*4*I;for(let z=0;z<R.count;z++){let X=z*x;g===!0&&(s.fromBufferAttribute(R,z),b[Z+X+0]=s.x,b[Z+X+1]=s.y,b[Z+X+2]=s.z,b[Z+X+3]=0),_===!0&&(s.fromBufferAttribute(F,z),b[Z+X+4]=s.x,b[Z+X+5]=s.y,b[Z+X+6]=s.z,b[Z+X+7]=0),M===!0&&(s.fromBufferAttribute(Y,z),b[Z+X+8]=s.x,b[Z+X+9]=s.y,b[Z+X+10]=s.z,b[Z+X+11]=Y.itemSize===4?s.w:1)}}h={count:f,texture:w,size:new Re(y,E)},n.set(o,h),o.addEventListener("dispose",T)}if(a.isInstancedMesh===!0&&a.morphTexture!==null)c.getUniforms().setValue(i,"morphTexture",a.morphTexture,t);else{let g=0;for(let M=0;M<l.length;M++)g+=l[M];let _=o.morphTargetsRelative?1:1-g;c.getUniforms().setValue(i,"morphTargetBaseInfluence",_),c.getUniforms().setValue(i,"morphTargetInfluences",l)}c.getUniforms().setValue(i,"morphTargetsTexture",h.texture,t),c.getUniforms().setValue(i,"morphTargetsTextureSize",h.size)}return{update:r}}function Ud(i,e,t,n,s){let r=new WeakMap;function a(l){let u=s.render.frame,f=l.geometry,h=e.get(l,f);if(r.get(h)!==u&&(e.update(h),r.set(h,u)),l.isInstancedMesh&&(l.hasEventListener("dispose",c)===!1&&l.addEventListener("dispose",c),r.get(l)!==u&&(t.update(l.instanceMatrix,i.ARRAY_BUFFER),l.instanceColor!==null&&t.update(l.instanceColor,i.ARRAY_BUFFER),r.set(l,u))),l.isSkinnedMesh){let g=l.skeleton;r.get(g)!==u&&(g.update(),r.set(g,u))}return h}function o(){r=new WeakMap}function c(l){let u=l.target;u.removeEventListener("dispose",c),n.releaseStatesOfObject(u),t.remove(u.instanceMatrix),u.instanceColor!==null&&t.remove(u.instanceColor)}return{update:a,dispose:o}}var Nd={[pa]:"LINEAR_TONE_MAPPING",[ma]:"REINHARD_TONE_MAPPING",[ga]:"CINEON_TONE_MAPPING",[_a]:"ACES_FILMIC_TONE_MAPPING",[va]:"AGX_TONE_MAPPING",[ya]:"NEUTRAL_TONE_MAPPING",[xa]:"CUSTOM_TONE_MAPPING"};function Fd(i,e,t,n,s,r){let a=new gt(e,t,{type:i,depthBuffer:s,stencilBuffer:r,samples:n?4:0,depthTexture:s?new En(e,t):void 0}),o=new gt(e,t,{type:It,depthBuffer:!1,stencilBuffer:!1}),c=new Tt;c.setAttribute("position",new ht([-1,3,0,-1,-1,0,3,-1,0],3)),c.setAttribute("uv",new ht([0,2,0,0,2,0],2));let l=new gr({uniforms:{tDiffuse:{value:null}},vertexShader:`
			precision highp float;

			uniform mat4 modelViewMatrix;
			uniform mat4 projectionMatrix;

			attribute vec3 position;
			attribute vec2 uv;

			varying vec2 vUv;

			void main() {
				vUv = uv;
				gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );
			}`,fragmentShader:`
			precision highp float;

			uniform sampler2D tDiffuse;

			varying vec2 vUv;

			#include <tonemapping_pars_fragment>
			#include <colorspace_pars_fragment>

			void main() {
				gl_FragColor = texture2D( tDiffuse, vUv );

				#ifdef LINEAR_TONE_MAPPING
					gl_FragColor.rgb = LinearToneMapping( gl_FragColor.rgb );
				#elif defined( REINHARD_TONE_MAPPING )
					gl_FragColor.rgb = ReinhardToneMapping( gl_FragColor.rgb );
				#elif defined( CINEON_TONE_MAPPING )
					gl_FragColor.rgb = CineonToneMapping( gl_FragColor.rgb );
				#elif defined( ACES_FILMIC_TONE_MAPPING )
					gl_FragColor.rgb = ACESFilmicToneMapping( gl_FragColor.rgb );
				#elif defined( AGX_TONE_MAPPING )
					gl_FragColor.rgb = AgXToneMapping( gl_FragColor.rgb );
				#elif defined( NEUTRAL_TONE_MAPPING )
					gl_FragColor.rgb = NeutralToneMapping( gl_FragColor.rgb );
				#elif defined( CUSTOM_TONE_MAPPING )
					gl_FragColor.rgb = CustomToneMapping( gl_FragColor.rgb );
				#endif

				#ifdef SRGB_TRANSFER
					gl_FragColor = sRGBTransferOETF( gl_FragColor );
				#endif
			}`,depthTest:!1,depthWrite:!1}),u=new Et(c,l),f=new si(-1,1,1,-1,0,1),h=null,g=null,_=!1,M,m=null,d=[],A=!1;this.setSize=function(C,y){a.setSize(C,y),o.setSize(C,y);for(let E=0;E<d.length;E++){let b=d[E];b.setSize&&b.setSize(C,y)}},this.setEffects=function(C){d=C,A=d.length>0&&d[0].isRenderPass===!0;let y=a.width,E=a.height;for(let b=0;b<d.length;b++){let w=d[b];w.setSize&&w.setSize(y,E)}},this.begin=function(C,y){if(_||C.toneMapping===jt&&d.length===0)return!1;if(m=y,y!==null){let E=y.width,b=y.height;(a.width!==E||a.height!==b)&&this.setSize(E,b)}return A===!1&&C.setRenderTarget(a),M=C.toneMapping,C.toneMapping=jt,!0},this.hasRenderPass=function(){return A},this.end=function(C,y){C.toneMapping=M,_=!0;let E=a,b=o;for(let w=0;w<d.length;w++){let x=d[w];if(x.enabled!==!1&&(x.render(C,b,E,y),x.needsSwap!==!1)){let T=E;E=b,b=T}}if(h!==C.outputColorSpace||g!==C.toneMapping){h=C.outputColorSpace,g=C.toneMapping,l.defines={},ze.getTransfer(h)===qe&&(l.defines.SRGB_TRANSFER="");let w=Nd[g];w&&(l.defines[w]=""),l.needsUpdate=!0}l.uniforms.tDiffuse.value=E.texture,C.setRenderTarget(m),C.render(u,f),m=null,_=!1},this.isCompositing=function(){return _},this.dispose=function(){a.depthTexture&&a.depthTexture.dispose(),a.dispose(),o.dispose(),c.dispose(),l.dispose()}}var Gl=new Ut,Ya=new En(1,1),Hl=new Ji,Wl=new fr,Xl=new is,bl=[],Tl=[],El=new Float32Array(16),Al=new Float32Array(9),wl=new Float32Array(4);function Ni(i,e,t){let n=i[0];if(n<=0||n>0)return i;let s=e*t,r=bl[s];if(r===void 0&&(r=new Float32Array(s),bl[s]=r),e!==0){n.toArray(r,0);for(let a=1,o=0;a!==e;++a)o+=t,i[a].toArray(r,o)}return r}function _t(i,e){if(i.length!==e.length)return!1;for(let t=0,n=i.length;t<n;t++)if(i[t]!==e[t])return!1;return!0}function xt(i,e){for(let t=0,n=e.length;t<n;t++)i[t]=e[t]}function E0(i,e){let t=Tl[e];t===void 0&&(t=new Int32Array(e),Tl[e]=t);for(let n=0;n!==e;++n)t[n]=i.allocateTextureUnit();return t}function Od(i,e){let t=this.cache;t[0]!==e&&(i.uniform1f(this.addr,e),t[0]=e)}function Bd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y)&&(i.uniform2f(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(_t(t,e))return;i.uniform2fv(this.addr,e),xt(t,e)}}function zd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z)&&(i.uniform3f(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else if(e.r!==void 0)(t[0]!==e.r||t[1]!==e.g||t[2]!==e.b)&&(i.uniform3f(this.addr,e.r,e.g,e.b),t[0]=e.r,t[1]=e.g,t[2]=e.b);else{if(_t(t,e))return;i.uniform3fv(this.addr,e),xt(t,e)}}function Vd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z||t[3]!==e.w)&&(i.uniform4f(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(_t(t,e))return;i.uniform4fv(this.addr,e),xt(t,e)}}function kd(i,e){let t=this.cache,n=e.elements;if(n===void 0){if(_t(t,e))return;i.uniformMatrix2fv(this.addr,!1,e),xt(t,e)}else{if(_t(t,n))return;wl.set(n),i.uniformMatrix2fv(this.addr,!1,wl),xt(t,n)}}function Gd(i,e){let t=this.cache,n=e.elements;if(n===void 0){if(_t(t,e))return;i.uniformMatrix3fv(this.addr,!1,e),xt(t,e)}else{if(_t(t,n))return;Al.set(n),i.uniformMatrix3fv(this.addr,!1,Al),xt(t,n)}}function Hd(i,e){let t=this.cache,n=e.elements;if(n===void 0){if(_t(t,e))return;i.uniformMatrix4fv(this.addr,!1,e),xt(t,e)}else{if(_t(t,n))return;El.set(n),i.uniformMatrix4fv(this.addr,!1,El),xt(t,n)}}function Wd(i,e){let t=this.cache;t[0]!==e&&(i.uniform1i(this.addr,e),t[0]=e)}function Xd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y)&&(i.uniform2i(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(_t(t,e))return;i.uniform2iv(this.addr,e),xt(t,e)}}function qd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z)&&(i.uniform3i(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else{if(_t(t,e))return;i.uniform3iv(this.addr,e),xt(t,e)}}function Yd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z||t[3]!==e.w)&&(i.uniform4i(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(_t(t,e))return;i.uniform4iv(this.addr,e),xt(t,e)}}function Zd(i,e){let t=this.cache;t[0]!==e&&(i.uniform1ui(this.addr,e),t[0]=e)}function Jd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y)&&(i.uniform2ui(this.addr,e.x,e.y),t[0]=e.x,t[1]=e.y);else{if(_t(t,e))return;i.uniform2uiv(this.addr,e),xt(t,e)}}function $d(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z)&&(i.uniform3ui(this.addr,e.x,e.y,e.z),t[0]=e.x,t[1]=e.y,t[2]=e.z);else{if(_t(t,e))return;i.uniform3uiv(this.addr,e),xt(t,e)}}function Kd(i,e){let t=this.cache;if(e.x!==void 0)(t[0]!==e.x||t[1]!==e.y||t[2]!==e.z||t[3]!==e.w)&&(i.uniform4ui(this.addr,e.x,e.y,e.z,e.w),t[0]=e.x,t[1]=e.y,t[2]=e.z,t[3]=e.w);else{if(_t(t,e))return;i.uniform4uiv(this.addr,e),xt(t,e)}}function Qd(i,e,t){let n=this.cache,s=t.allocateTextureUnit();n[0]!==s&&(i.uniform1i(this.addr,s),n[0]=s);let r;this.type===i.SAMPLER_2D_SHADOW?(Ya.compareFunction=t.isReversedDepthBuffer()?x0:_0,r=Ya):r=Gl,t.setTexture2D(e||r,s)}function jd(i,e,t){let n=this.cache,s=t.allocateTextureUnit();n[0]!==s&&(i.uniform1i(this.addr,s),n[0]=s),t.setTexture3D(e||Wl,s)}function ef(i,e,t){let n=this.cache,s=t.allocateTextureUnit();n[0]!==s&&(i.uniform1i(this.addr,s),n[0]=s),t.setTextureCube(e||Xl,s)}function tf(i,e,t){let n=this.cache,s=t.allocateTextureUnit();n[0]!==s&&(i.uniform1i(this.addr,s),n[0]=s),t.setTexture2DArray(e||Hl,s)}function nf(i){switch(i){case 5126:return Od;case 35664:return Bd;case 35665:return zd;case 35666:return Vd;case 35674:return kd;case 35675:return Gd;case 35676:return Hd;case 5124:case 35670:return Wd;case 35667:case 35671:return Xd;case 35668:case 35672:return qd;case 35669:case 35673:return Yd;case 5125:return Zd;case 36294:return Jd;case 36295:return $d;case 36296:return Kd;case 35678:case 36198:case 36298:case 36306:case 35682:return Qd;case 35679:case 36299:case 36307:return jd;case 35680:case 36300:case 36308:case 36293:return ef;case 36289:case 36303:case 36311:case 36292:return tf}}function sf(i,e){i.uniform1fv(this.addr,e)}function rf(i,e){let t=Ni(e,this.size,2);i.uniform2fv(this.addr,t)}function af(i,e){let t=Ni(e,this.size,3);i.uniform3fv(this.addr,t)}function of(i,e){let t=Ni(e,this.size,4);i.uniform4fv(this.addr,t)}function lf(i,e){let t=Ni(e,this.size,4);i.uniformMatrix2fv(this.addr,!1,t)}function cf(i,e){let t=Ni(e,this.size,9);i.uniformMatrix3fv(this.addr,!1,t)}function hf(i,e){let t=Ni(e,this.size,16);i.uniformMatrix4fv(this.addr,!1,t)}function uf(i,e){i.uniform1iv(this.addr,e)}function df(i,e){i.uniform2iv(this.addr,e)}function ff(i,e){i.uniform3iv(this.addr,e)}function pf(i,e){i.uniform4iv(this.addr,e)}function mf(i,e){i.uniform1uiv(this.addr,e)}function gf(i,e){i.uniform2uiv(this.addr,e)}function _f(i,e){i.uniform3uiv(this.addr,e)}function xf(i,e){i.uniform4uiv(this.addr,e)}function vf(i,e,t){let n=this.cache,s=e.length,r=E0(t,s);_t(n,r)||(i.uniform1iv(this.addr,r),xt(n,r));let a;this.type===i.SAMPLER_2D_SHADOW?a=Ya:a=Gl;for(let o=0;o!==s;++o)t.setTexture2D(e[o]||a,r[o])}function yf(i,e,t){let n=this.cache,s=e.length,r=E0(t,s);_t(n,r)||(i.uniform1iv(this.addr,r),xt(n,r));for(let a=0;a!==s;++a)t.setTexture3D(e[a]||Wl,r[a])}function Mf(i,e,t){let n=this.cache,s=e.length,r=E0(t,s);_t(n,r)||(i.uniform1iv(this.addr,r),xt(n,r));for(let a=0;a!==s;++a)t.setTextureCube(e[a]||Xl,r[a])}function Sf(i,e,t){let n=this.cache,s=e.length,r=E0(t,s);_t(n,r)||(i.uniform1iv(this.addr,r),xt(n,r));for(let a=0;a!==s;++a)t.setTexture2DArray(e[a]||Hl,r[a])}function bf(i){switch(i){case 5126:return sf;case 35664:return rf;case 35665:return af;case 35666:return of;case 35674:return lf;case 35675:return cf;case 35676:return hf;case 5124:case 35670:return uf;case 35667:case 35671:return df;case 35668:case 35672:return ff;case 35669:case 35673:return pf;case 5125:return mf;case 36294:return gf;case 36295:return _f;case 36296:return xf;case 35678:case 36198:case 36298:case 36306:case 35682:return vf;case 35679:case 36299:case 36307:return yf;case 35680:case 36300:case 36308:case 36293:return Mf;case 36289:case 36303:case 36311:case 36292:return Sf}}var Za=class{constructor(e,t,n){this.id=e,this.addr=n,this.cache=[],this.type=t.type,this.setValue=nf(t.type)}},Ja=class{constructor(e,t,n){this.id=e,this.addr=n,this.cache=[],this.type=t.type,this.size=t.size,this.setValue=bf(t.type)}},$a=class{constructor(e){this.id=e,this.seq=[],this.map={}}setValue(e,t,n){let s=this.seq;for(let r=0,a=s.length;r!==a;++r){let o=s[r];o.setValue(e,t[o.id],n)}}},Xa=/(\w+)(\])?(\[|\.)?/g;function Cl(i,e){i.seq.push(e),i.map[e.id]=e}function Tf(i,e,t){let n=i.name,s=n.length;for(Xa.lastIndex=0;;){let r=Xa.exec(n),a=Xa.lastIndex,o=r[1],c=r[2]==="]",l=r[3];if(c&&(o=o|0),l===void 0||l==="["&&a+2===s){Cl(t,l===void 0?new Za(o,i,e):new Ja(o,i,e));break}else{let f=t.map[o];f===void 0&&(f=new $a(o),Cl(t,f)),t=f}}}var Ui=class{constructor(e,t){this.seq=[],this.map={};let n=e.getProgramParameter(t,e.ACTIVE_UNIFORMS);for(let a=0;a<n;++a){let o=e.getActiveUniform(t,a),c=e.getUniformLocation(t,o.name);Tf(o,c,this)}let s=[],r=[];for(let a of this.seq)a.type===e.SAMPLER_2D_SHADOW||a.type===e.SAMPLER_CUBE_SHADOW||a.type===e.SAMPLER_2D_ARRAY_SHADOW?s.push(a):r.push(a);s.length>0&&(this.seq=s.concat(r))}setValue(e,t,n,s){let r=this.map[t];r!==void 0&&r.setValue(e,n,s)}setOptional(e,t,n){let s=t[n];s!==void 0&&this.setValue(e,n,s)}static upload(e,t,n,s){for(let r=0,a=t.length;r!==a;++r){let o=t[r],c=n[o.id];c.needsUpdate!==!1&&o.setValue(e,c.value,s)}}static seqWithValue(e,t){let n=[];for(let s=0,r=e.length;s!==r;++s){let a=e[s];a.id in t&&n.push(a)}return n}};function Rl(i,e,t){let n=i.createShader(e);return i.shaderSource(n,t),i.compileShader(n),n}var Ef=37297,Af=0;function wf(i,e){let t=i.split(`
`),n=[],s=Math.max(e-6,0),r=Math.min(e+6,t.length);for(let a=s;a<r;a++){let o=a+1;n.push(`${o===e?">":" "} ${o}: ${t[a]}`)}return n.join(`
`)}var Pl=new Ie;function Cf(i){ze._getMatrix(Pl,ze.workingColorSpace,i);let e=`mat3( ${Pl.elements.map(t=>t.toFixed(4))} )`;switch(ze.getTransfer(i)){case qi:return[e,"LinearTransferOETF"];case qe:return[e,"sRGBTransferOETF"];default:return we("WebGLProgram: Unsupported color space: ",i),[e,"LinearTransferOETF"]}}function Il(i,e,t){let n=i.getShaderParameter(e,i.COMPILE_STATUS),r=(i.getShaderInfoLog(e)||"").trim();if(n&&r==="")return"";let a=/ERROR: 0:(\d+)/.exec(r);if(a){let o=parseInt(a[1]);return t.toUpperCase()+`

`+r+`

`+wf(i.getShaderSource(e),o)}else return r}function Rf(i,e){let t=Cf(e);return[`vec4 ${i}( vec4 value ) {`,`	return ${t[1]}( vec4( value.rgb * ${t[0]}, value.a ) );`,"}"].join(`
`)}var Pf={[pa]:"Linear",[ma]:"Reinhard",[ga]:"Cineon",[_a]:"ACESFilmic",[va]:"AgX",[ya]:"Neutral",[xa]:"Custom"};function If(i,e){let t=Pf[e];return t===void 0?(we("WebGLProgram: Unsupported toneMapping:",e),"vec3 "+i+"( vec3 color ) { return LinearToneMapping( color ); }"):"vec3 "+i+"( vec3 color ) { return "+t+"ToneMapping( color ); }"}var y0=new N;function Lf(){ze.getLuminanceCoefficients(y0);let i=y0.x.toFixed(4),e=y0.y.toFixed(4),t=y0.z.toFixed(4);return["float luminance( const in vec3 rgb ) {",`	const vec3 weights = vec3( ${i}, ${e}, ${t} );`,"	return dot( weights, rgb );","}"].join(`
`)}function Df(i){return[i.extensionClipCullDistance?"#extension GL_ANGLE_clip_cull_distance : require":"",i.extensionMultiDraw?"#extension GL_ANGLE_multi_draw : require":""].filter(Es).join(`
`)}function Uf(i){let e=[];for(let t in i){let n=i[t];n!==!1&&e.push("#define "+t+" "+n)}return e.join(`
`)}function Nf(i,e){let t={},n=i.getProgramParameter(e,i.ACTIVE_ATTRIBUTES);for(let s=0;s<n;s++){let r=i.getActiveAttrib(e,s),a=r.name,o=1;r.type===i.FLOAT_MAT2&&(o=2),r.type===i.FLOAT_MAT3&&(o=3),r.type===i.FLOAT_MAT4&&(o=4),t[a]={type:r.type,location:i.getAttribLocation(e,a),locationSize:o}}return t}function Es(i){return i!==""}function Ll(i,e){let t=e.numSpotLightShadows+e.numSpotLightMaps-e.numSpotLightShadowsWithMaps;return i.replace(/NUM_DIR_LIGHTS/g,e.numDirLights).replace(/NUM_SPOT_LIGHTS/g,e.numSpotLights).replace(/NUM_SPOT_LIGHT_MAPS/g,e.numSpotLightMaps).replace(/NUM_SPOT_LIGHT_COORDS/g,t).replace(/NUM_RECT_AREA_LIGHTS/g,e.numRectAreaLights).replace(/NUM_POINT_LIGHTS/g,e.numPointLights).replace(/NUM_HEMI_LIGHTS/g,e.numHemiLights).replace(/NUM_DIR_LIGHT_SHADOWS/g,e.numDirLightShadows).replace(/NUM_SPOT_LIGHT_SHADOWS_WITH_MAPS/g,e.numSpotLightShadowsWithMaps).replace(/NUM_SPOT_LIGHT_SHADOWS/g,e.numSpotLightShadows).replace(/NUM_POINT_LIGHT_SHADOWS/g,e.numPointLightShadows)}function Dl(i,e){return i.replace(/NUM_CLIPPING_PLANES/g,e.numClippingPlanes).replace(/UNION_CLIPPING_PLANES/g,e.numClippingPlanes-e.numClipIntersection)}var Ff=/^[ \t]*#include +<([\w\d./]+)>/gm;function Ka(i){return i.replace(Ff,Bf)}var Of=new Map;function Bf(i,e){let t=Fe[e];if(t===void 0){let n=Of.get(e);if(n!==void 0)t=Fe[n],we('WebGLRenderer: Shader chunk "%s" has been deprecated. Use "%s" instead.',e,n);else throw new Error("THREE.WebGLProgram: Can not resolve #include <"+e+">")}return Ka(t)}var zf=/#pragma unroll_loop_start\s+for\s*\(\s*int\s+i\s*=\s*(\d+)\s*;\s*i\s*<\s*(\d+)\s*;\s*i\s*\+\+\s*\)\s*{([\s\S]+?)}\s+#pragma unroll_loop_end/g;function Ul(i){return i.replace(zf,Vf)}function Vf(i,e,t,n){let s="";for(let r=parseInt(e);r<parseInt(t);r++)s+=n.replace(/\[\s*i\s*\]/g,"[ "+r+" ]").replace(/UNROLLED_LOOP_INDEX/g,r);return s}function Nl(i){let e=`precision ${i.precision} float;
	precision ${i.precision} int;
	precision ${i.precision} sampler2D;
	precision ${i.precision} samplerCube;
	precision ${i.precision} sampler3D;
	precision ${i.precision} sampler2DArray;
	precision ${i.precision} sampler2DShadow;
	precision ${i.precision} samplerCubeShadow;
	precision ${i.precision} sampler2DArrayShadow;
	precision ${i.precision} isampler2D;
	precision ${i.precision} isampler3D;
	precision ${i.precision} isamplerCube;
	precision ${i.precision} isampler2DArray;
	precision ${i.precision} usampler2D;
	precision ${i.precision} usampler3D;
	precision ${i.precision} usamplerCube;
	precision ${i.precision} usampler2DArray;
	`;return i.precision==="highp"?e+=`
#define HIGH_PRECISION`:i.precision==="mediump"?e+=`
#define MEDIUM_PRECISION`:i.precision==="lowp"&&(e+=`
#define LOW_PRECISION`),e}var kf={[ds]:"SHADOWMAP_TYPE_PCF",[Pi]:"SHADOWMAP_TYPE_VSM"};function Gf(i){return kf[i.shadowMapType]||"SHADOWMAP_TYPE_BASIC"}var Hf={[Wn]:"ENVMAP_TYPE_CUBE",[ri]:"ENVMAP_TYPE_CUBE",[ps]:"ENVMAP_TYPE_CUBE_UV"};function Wf(i){return i.envMap===!1?"ENVMAP_TYPE_CUBE":Hf[i.envMapMode]||"ENVMAP_TYPE_CUBE"}var Xf={[ri]:"ENVMAP_MODE_REFRACTION"};function qf(i){return i.envMap===!1?"ENVMAP_MODE_REFLECTION":Xf[i.envMapMode]||"ENVMAP_MODE_REFLECTION"}var Yf={[fa]:"ENVMAP_BLENDING_MULTIPLY",[tl]:"ENVMAP_BLENDING_MIX",[nl]:"ENVMAP_BLENDING_ADD"};function Zf(i){return i.envMap===!1?"ENVMAP_BLENDING_NONE":Yf[i.combine]||"ENVMAP_BLENDING_NONE"}function Jf(i){let e=i.envMapCubeUVHeight;if(e===null)return null;let t=Math.log2(e)-2,n=1/e;return{texelWidth:1/(3*Math.max(Math.pow(2,t),112)),texelHeight:n,maxMip:t}}function $f(i,e,t,n){let s=i.getContext(),r=t.defines,a=t.vertexShader,o=t.fragmentShader,c=Gf(t),l=Wf(t),u=qf(t),f=Zf(t),h=Jf(t),g=Df(t),_=Uf(r),M=s.createProgram(),m,d,A=t.glslVersion?"#version "+t.glslVersion+`
`:"";t.isRawShaderMaterial?(m=["#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,_].filter(Es).join(`
`),m.length>0&&(m+=`
`),d=["#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,_].filter(Es).join(`
`),d.length>0&&(d+=`
`)):(m=[Nl(t),"#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,_,t.extensionClipCullDistance?"#define USE_CLIP_DISTANCE":"",t.batching?"#define USE_BATCHING":"",t.batchingColor?"#define USE_BATCHING_COLOR":"",t.instancing?"#define USE_INSTANCING":"",t.instancingColor?"#define USE_INSTANCING_COLOR":"",t.instancingMorph?"#define USE_INSTANCING_MORPH":"",t.useFog&&t.fog?"#define USE_FOG":"",t.useFog&&t.fogExp2?"#define FOG_EXP2":"",t.map?"#define USE_MAP":"",t.envMap?"#define USE_ENVMAP":"",t.envMap?"#define "+u:"",t.lightMap?"#define USE_LIGHTMAP":"",t.aoMap?"#define USE_AOMAP":"",t.bumpMap?"#define USE_BUMPMAP":"",t.normalMap?"#define USE_NORMALMAP":"",t.normalMapObjectSpace?"#define USE_NORMALMAP_OBJECTSPACE":"",t.normalMapTangentSpace?"#define USE_NORMALMAP_TANGENTSPACE":"",t.displacementMap?"#define USE_DISPLACEMENTMAP":"",t.emissiveMap?"#define USE_EMISSIVEMAP":"",t.anisotropy?"#define USE_ANISOTROPY":"",t.anisotropyMap?"#define USE_ANISOTROPYMAP":"",t.clearcoatMap?"#define USE_CLEARCOATMAP":"",t.clearcoatRoughnessMap?"#define USE_CLEARCOAT_ROUGHNESSMAP":"",t.clearcoatNormalMap?"#define USE_CLEARCOAT_NORMALMAP":"",t.iridescenceMap?"#define USE_IRIDESCENCEMAP":"",t.iridescenceThicknessMap?"#define USE_IRIDESCENCE_THICKNESSMAP":"",t.specularMap?"#define USE_SPECULARMAP":"",t.specularColorMap?"#define USE_SPECULAR_COLORMAP":"",t.specularIntensityMap?"#define USE_SPECULAR_INTENSITYMAP":"",t.roughnessMap?"#define USE_ROUGHNESSMAP":"",t.metalnessMap?"#define USE_METALNESSMAP":"",t.alphaMap?"#define USE_ALPHAMAP":"",t.alphaHash?"#define USE_ALPHAHASH":"",t.transmission?"#define USE_TRANSMISSION":"",t.transmissionMap?"#define USE_TRANSMISSIONMAP":"",t.thicknessMap?"#define USE_THICKNESSMAP":"",t.sheenColorMap?"#define USE_SHEEN_COLORMAP":"",t.sheenRoughnessMap?"#define USE_SHEEN_ROUGHNESSMAP":"",t.mapUv?"#define MAP_UV "+t.mapUv:"",t.alphaMapUv?"#define ALPHAMAP_UV "+t.alphaMapUv:"",t.lightMapUv?"#define LIGHTMAP_UV "+t.lightMapUv:"",t.aoMapUv?"#define AOMAP_UV "+t.aoMapUv:"",t.emissiveMapUv?"#define EMISSIVEMAP_UV "+t.emissiveMapUv:"",t.bumpMapUv?"#define BUMPMAP_UV "+t.bumpMapUv:"",t.normalMapUv?"#define NORMALMAP_UV "+t.normalMapUv:"",t.displacementMapUv?"#define DISPLACEMENTMAP_UV "+t.displacementMapUv:"",t.metalnessMapUv?"#define METALNESSMAP_UV "+t.metalnessMapUv:"",t.roughnessMapUv?"#define ROUGHNESSMAP_UV "+t.roughnessMapUv:"",t.anisotropyMapUv?"#define ANISOTROPYMAP_UV "+t.anisotropyMapUv:"",t.clearcoatMapUv?"#define CLEARCOATMAP_UV "+t.clearcoatMapUv:"",t.clearcoatNormalMapUv?"#define CLEARCOAT_NORMALMAP_UV "+t.clearcoatNormalMapUv:"",t.clearcoatRoughnessMapUv?"#define CLEARCOAT_ROUGHNESSMAP_UV "+t.clearcoatRoughnessMapUv:"",t.iridescenceMapUv?"#define IRIDESCENCEMAP_UV "+t.iridescenceMapUv:"",t.iridescenceThicknessMapUv?"#define IRIDESCENCE_THICKNESSMAP_UV "+t.iridescenceThicknessMapUv:"",t.sheenColorMapUv?"#define SHEEN_COLORMAP_UV "+t.sheenColorMapUv:"",t.sheenRoughnessMapUv?"#define SHEEN_ROUGHNESSMAP_UV "+t.sheenRoughnessMapUv:"",t.specularMapUv?"#define SPECULARMAP_UV "+t.specularMapUv:"",t.specularColorMapUv?"#define SPECULAR_COLORMAP_UV "+t.specularColorMapUv:"",t.specularIntensityMapUv?"#define SPECULAR_INTENSITYMAP_UV "+t.specularIntensityMapUv:"",t.transmissionMapUv?"#define TRANSMISSIONMAP_UV "+t.transmissionMapUv:"",t.thicknessMapUv?"#define THICKNESSMAP_UV "+t.thicknessMapUv:"",t.vertexTangents&&t.flatShading===!1?"#define USE_TANGENT":"",t.vertexNormals?"#define HAS_NORMAL":"",t.vertexColors?"#define USE_COLOR":"",t.vertexAlphas?"#define USE_COLOR_ALPHA":"",t.vertexUv1s?"#define USE_UV1":"",t.vertexUv2s?"#define USE_UV2":"",t.vertexUv3s?"#define USE_UV3":"",t.pointsUvs?"#define USE_POINTS_UV":"",t.flatShading?"#define FLAT_SHADED":"",t.skinning?"#define USE_SKINNING":"",t.morphTargets?"#define USE_MORPHTARGETS":"",t.morphNormals&&t.flatShading===!1?"#define USE_MORPHNORMALS":"",t.morphColors?"#define USE_MORPHCOLORS":"",t.morphTargetsCount>0?"#define MORPHTARGETS_TEXTURE_STRIDE "+t.morphTextureStride:"",t.morphTargetsCount>0?"#define MORPHTARGETS_COUNT "+t.morphTargetsCount:"",t.doubleSided?"#define DOUBLE_SIDED":"",t.flipSided?"#define FLIP_SIDED":"",t.shadowMapEnabled?"#define USE_SHADOWMAP":"",t.shadowMapEnabled?"#define "+c:"",t.sizeAttenuation?"#define USE_SIZEATTENUATION":"",t.numLightProbes>0?"#define USE_LIGHT_PROBES":"",t.logarithmicDepthBuffer?"#define USE_LOGARITHMIC_DEPTH_BUFFER":"",t.reversedDepthBuffer?"#define USE_REVERSED_DEPTH_BUFFER":"","uniform mat4 modelMatrix;","uniform mat4 modelViewMatrix;","uniform mat4 projectionMatrix;","uniform mat4 viewMatrix;","uniform mat3 normalMatrix;","uniform vec3 cameraPosition;","uniform bool isOrthographic;","#ifdef USE_INSTANCING","	attribute mat4 instanceMatrix;","#endif","#ifdef USE_INSTANCING_COLOR","	attribute vec3 instanceColor;","#endif","#ifdef USE_INSTANCING_MORPH","	uniform sampler2D morphTexture;","#endif","attribute vec3 position;","attribute vec3 normal;","attribute vec2 uv;","#ifdef USE_UV1","	attribute vec2 uv1;","#endif","#ifdef USE_UV2","	attribute vec2 uv2;","#endif","#ifdef USE_UV3","	attribute vec2 uv3;","#endif","#ifdef USE_TANGENT","	attribute vec4 tangent;","#endif","#if defined( USE_COLOR_ALPHA )","	attribute vec4 color;","#elif defined( USE_COLOR )","	attribute vec3 color;","#endif","#ifdef USE_SKINNING","	attribute vec4 skinIndex;","	attribute vec4 skinWeight;","#endif",`
`].filter(Es).join(`
`),d=[Nl(t),"#define SHADER_TYPE "+t.shaderType,"#define SHADER_NAME "+t.shaderName,_,t.useFog&&t.fog?"#define USE_FOG":"",t.useFog&&t.fogExp2?"#define FOG_EXP2":"",t.alphaToCoverage?"#define ALPHA_TO_COVERAGE":"",t.map?"#define USE_MAP":"",t.matcap?"#define USE_MATCAP":"",t.envMap?"#define USE_ENVMAP":"",t.envMap?"#define "+l:"",t.envMap?"#define "+u:"",t.envMap?"#define "+f:"",h?"#define CUBEUV_TEXEL_WIDTH "+h.texelWidth:"",h?"#define CUBEUV_TEXEL_HEIGHT "+h.texelHeight:"",h?"#define CUBEUV_MAX_MIP "+h.maxMip+".0":"",t.lightMap?"#define USE_LIGHTMAP":"",t.aoMap?"#define USE_AOMAP":"",t.bumpMap?"#define USE_BUMPMAP":"",t.normalMap?"#define USE_NORMALMAP":"",t.normalMapObjectSpace?"#define USE_NORMALMAP_OBJECTSPACE":"",t.normalMapTangentSpace?"#define USE_NORMALMAP_TANGENTSPACE":"",t.packedNormalMap?"#define USE_PACKED_NORMALMAP":"",t.emissiveMap?"#define USE_EMISSIVEMAP":"",t.anisotropy?"#define USE_ANISOTROPY":"",t.anisotropyMap?"#define USE_ANISOTROPYMAP":"",t.clearcoat?"#define USE_CLEARCOAT":"",t.clearcoatMap?"#define USE_CLEARCOATMAP":"",t.clearcoatRoughnessMap?"#define USE_CLEARCOAT_ROUGHNESSMAP":"",t.clearcoatNormalMap?"#define USE_CLEARCOAT_NORMALMAP":"",t.dispersion?"#define USE_DISPERSION":"",t.iridescence?"#define USE_IRIDESCENCE":"",t.iridescenceMap?"#define USE_IRIDESCENCEMAP":"",t.iridescenceThicknessMap?"#define USE_IRIDESCENCE_THICKNESSMAP":"",t.specularMap?"#define USE_SPECULARMAP":"",t.specularColorMap?"#define USE_SPECULAR_COLORMAP":"",t.specularIntensityMap?"#define USE_SPECULAR_INTENSITYMAP":"",t.roughnessMap?"#define USE_ROUGHNESSMAP":"",t.metalnessMap?"#define USE_METALNESSMAP":"",t.alphaMap?"#define USE_ALPHAMAP":"",t.alphaTest?"#define USE_ALPHATEST":"",t.alphaHash?"#define USE_ALPHAHASH":"",t.sheen?"#define USE_SHEEN":"",t.sheenColorMap?"#define USE_SHEEN_COLORMAP":"",t.sheenRoughnessMap?"#define USE_SHEEN_ROUGHNESSMAP":"",t.transmission?"#define USE_TRANSMISSION":"",t.transmissionMap?"#define USE_TRANSMISSIONMAP":"",t.thicknessMap?"#define USE_THICKNESSMAP":"",t.vertexTangents&&t.flatShading===!1?"#define USE_TANGENT":"",t.vertexColors||t.instancingColor?"#define USE_COLOR":"",t.vertexAlphas||t.batchingColor?"#define USE_COLOR_ALPHA":"",t.vertexUv1s?"#define USE_UV1":"",t.vertexUv2s?"#define USE_UV2":"",t.vertexUv3s?"#define USE_UV3":"",t.pointsUvs?"#define USE_POINTS_UV":"",t.gradientMap?"#define USE_GRADIENTMAP":"",t.flatShading?"#define FLAT_SHADED":"",t.doubleSided?"#define DOUBLE_SIDED":"",t.flipSided?"#define FLIP_SIDED":"",t.shadowMapEnabled?"#define USE_SHADOWMAP":"",t.shadowMapEnabled?"#define "+c:"",t.premultipliedAlpha?"#define PREMULTIPLIED_ALPHA":"",t.numLightProbes>0?"#define USE_LIGHT_PROBES":"",t.numLightProbeGrids>0?"#define USE_LIGHT_PROBES_GRID":"",t.decodeVideoTexture?"#define DECODE_VIDEO_TEXTURE":"",t.decodeVideoTextureEmissive?"#define DECODE_VIDEO_TEXTURE_EMISSIVE":"",t.logarithmicDepthBuffer?"#define USE_LOGARITHMIC_DEPTH_BUFFER":"",t.reversedDepthBuffer?"#define USE_REVERSED_DEPTH_BUFFER":"","uniform mat4 viewMatrix;","uniform vec3 cameraPosition;","uniform bool isOrthographic;",t.toneMapping!==jt?"#define TONE_MAPPING":"",t.toneMapping!==jt?Fe.tonemapping_pars_fragment:"",t.toneMapping!==jt?If("toneMapping",t.toneMapping):"",t.dithering?"#define DITHERING":"",t.opaque?"#define OPAQUE":"",Fe.colorspace_pars_fragment,Rf("linearToOutputTexel",t.outputColorSpace),Lf(),t.useDepthPacking?"#define DEPTH_PACKING "+t.depthPacking:"",`
`].filter(Es).join(`
`)),a=Ka(a),a=Ll(a,t),a=Dl(a,t),o=Ka(o),o=Ll(o,t),o=Dl(o,t),a=Ul(a),o=Ul(o),t.isRawShaderMaterial!==!0&&(A=`#version 300 es
`,m=[g,"#define attribute in","#define varying out","#define texture2D texture"].join(`
`)+`
`+m,d=["#define varying in",t.glslVersion===Pa?"":"layout(location = 0) out highp vec4 pc_fragColor;",t.glslVersion===Pa?"":"#define gl_FragColor pc_fragColor","#define gl_FragDepthEXT gl_FragDepth","#define texture2D texture","#define textureCube texture","#define texture2DProj textureProj","#define texture2DLodEXT textureLod","#define texture2DProjLodEXT textureProjLod","#define textureCubeLodEXT textureLod","#define texture2DGradEXT textureGrad","#define texture2DProjGradEXT textureProjGrad","#define textureCubeGradEXT textureGrad"].join(`
`)+`
`+d);let C=A+m+a,y=A+d+o,E=Rl(s,s.VERTEX_SHADER,C),b=Rl(s,s.FRAGMENT_SHADER,y);s.attachShader(M,E),s.attachShader(M,b),t.index0AttributeName!==void 0?s.bindAttribLocation(M,0,t.index0AttributeName):t.hasPositionAttribute===!0&&s.bindAttribLocation(M,0,"position"),s.linkProgram(M);function w(R){if(i.debug.checkShaderErrors){let F=s.getProgramInfoLog(M)||"",Y=s.getShaderInfoLog(E)||"",Z=s.getShaderInfoLog(b)||"",z=F.trim(),X=Y.trim(),H=Z.trim(),O=!0,Q=!0;if(s.getProgramParameter(M,s.LINK_STATUS)===!1)if(O=!1,typeof i.debug.onShaderError=="function")i.debug.onShaderError(s,M,E,b);else{let te=Il(s,E,"vertex"),de=Il(s,b,"fragment");Ce("WebGLProgram: Shader Error "+s.getError()+" - VALIDATE_STATUS "+s.getProgramParameter(M,s.VALIDATE_STATUS)+`

Material Name: `+R.name+`
Material Type: `+R.type+`

Program Info Log: `+z+`
`+te+`
`+de)}else z!==""?we("WebGLProgram: Program Info Log:",z):(X===""||H==="")&&(Q=!1);Q&&(R.diagnostics={runnable:O,programLog:z,vertexShader:{log:X,prefix:m},fragmentShader:{log:H,prefix:d}})}s.deleteShader(E),s.deleteShader(b),x=new Ui(s,M),T=Nf(s,M)}let x;this.getUniforms=function(){return x===void 0&&w(this),x};let T;this.getAttributes=function(){return T===void 0&&w(this),T};let I=t.rendererExtensionParallelShaderCompile===!1;return this.isReady=function(){return I===!1&&(I=s.getProgramParameter(M,Ef)),I},this.destroy=function(){n.releaseStatesOfProgram(this),s.deleteProgram(M),this.program=void 0},this.type=t.shaderType,this.name=t.shaderName,this.id=Af++,this.cacheKey=e,this.usedTimes=1,this.program=M,this.vertexShader=E,this.fragmentShader=b,this}var Kf=0,Qa=class{constructor(){this.shaderCache=new Map,this.materialCache=new Map}update(e,t,n){let s=this._getShaderCacheForMaterial(e);return s.has(t)===!1&&(s.add(t),t.usedTimes++),s.has(n)===!1&&(s.add(n),n.usedTimes++),this}remove(e){let t=this.materialCache.get(e);for(let n of t)n.usedTimes--,n.usedTimes===0&&this.shaderCache.delete(n.code);return this.materialCache.delete(e),this}getVertexShaderStage(e){return this._getShaderStage(e.vertexShader)}getFragmentShaderStage(e){return this._getShaderStage(e.fragmentShader)}dispose(){this.shaderCache.clear(),this.materialCache.clear()}_getShaderCacheForMaterial(e){let t=this.materialCache,n=t.get(e);return n===void 0&&(n=new Set,t.set(e,n)),n}_getShaderStage(e){let t=this.shaderCache,n=t.get(e);return n===void 0&&(n=new ja(e),t.set(e,n)),n}},ja=class{constructor(e){this.id=Kf++,this.code=e,this.usedTimes=0}};function Qf(i){return i===Yn||i===ys||i===Ms}function jf(i,e,t,n,s,r){let a=new $i,o=new Qa,c=new Set,l=[],u=new Map,f=n.logarithmicDepthBuffer,h=n.precision,g={MeshDepthMaterial:"depth",MeshDistanceMaterial:"distance",MeshNormalMaterial:"normal",MeshBasicMaterial:"basic",MeshLambertMaterial:"lambert",MeshPhongMaterial:"phong",MeshToonMaterial:"toon",MeshStandardMaterial:"physical",MeshPhysicalMaterial:"physical",MeshMatcapMaterial:"matcap",LineBasicMaterial:"basic",LineDashedMaterial:"dashed",PointsMaterial:"points",ShadowMaterial:"shadow",SpriteMaterial:"sprite"};function _(x){return c.add(x),x===0?"uv":`uv${x}`}function M(x,T,I,R,F,Y){let Z=R.fog,z=F.geometry,X=x.isMeshStandardMaterial||x.isMeshLambertMaterial||x.isMeshPhongMaterial?R.environment:null,H=x.isMeshStandardMaterial||x.isMeshLambertMaterial&&!x.envMap||x.isMeshPhongMaterial&&!x.envMap,O=e.get(x.envMap||X,H),Q=O&&O.mapping===ps?O.image.height:null,te=g[x.type];x.precision!==null&&(h=n.getMaxPrecision(x.precision),h!==x.precision&&we("WebGLProgram.getParameters:",x.precision,"not supported, using",h,"instead."));let de=z.morphAttributes.position||z.morphAttributes.normal||z.morphAttributes.color,me=de!==void 0?de.length:0,He=0;z.morphAttributes.position!==void 0&&(He=1),z.morphAttributes.normal!==void 0&&(He=2),z.morphAttributes.color!==void 0&&(He=3);let nt,We,K,se;if(te){let xe=gn[te];nt=xe.vertexShader,We=xe.fragmentShader}else{nt=x.vertexShader,We=x.fragmentShader;let xe=o.getVertexShaderStage(x),st=o.getFragmentShaderStage(x);o.update(x,xe,st),K=xe.id,se=st.id}let ee=i.getRenderTarget(),Pe=i.state.buffers.depth.getReversed(),De=F.isInstancedMesh===!0,Ee=F.isBatchedMesh===!0,ot=!!x.map,Be=!!x.matcap,Je=!!O,Xe=!!x.aoMap,ke=!!x.lightMap,dt=!!x.bumpMap&&x.wireframe===!1,mt=!!x.normalMap,vt=!!x.displacementMap,St=!!x.emissiveMap,it=!!x.metalnessMap,ft=!!x.roughnessMap,L=x.anisotropy>0,Ft=x.clearcoat>0,Ye=x.dispersion>0,S=x.iridescence>0,p=x.sheen>0,U=x.transmission>0,k=L&&!!x.anisotropyMap,W=Ft&&!!x.clearcoatMap,ne=Ft&&!!x.clearcoatNormalMap,re=Ft&&!!x.clearcoatRoughnessMap,q=S&&!!x.iridescenceMap,$=S&&!!x.iridescenceThicknessMap,ae=p&&!!x.sheenColorMap,Me=p&&!!x.sheenRoughnessMap,ce=!!x.specularMap,oe=!!x.specularColorMap,Te=!!x.specularIntensityMap,Ae=U&&!!x.transmissionMap,Ue=U&&!!x.thicknessMap,P=!!x.gradientMap,ie=!!x.alphaMap,J=x.alphaTest>0,le=!!x.alphaHash,pe=!!x.extensions,j=jt;x.toneMapped&&(ee===null||ee.isXRRenderTarget===!0)&&(j=i.toneMapping);let ye={shaderID:te,shaderType:x.type,shaderName:x.name,vertexShader:nt,fragmentShader:We,defines:x.defines,customVertexShaderID:K,customFragmentShaderID:se,isRawShaderMaterial:x.isRawShaderMaterial===!0,glslVersion:x.glslVersion,precision:h,batching:Ee,batchingColor:Ee&&F._colorsTexture!==null,instancing:De,instancingColor:De&&F.instanceColor!==null,instancingMorph:De&&F.morphTexture!==null,outputColorSpace:ee===null?i.outputColorSpace:ee.isXRRenderTarget===!0?ee.texture.colorSpace:ze.workingColorSpace,alphaToCoverage:!!x.alphaToCoverage,map:ot,matcap:Be,envMap:Je,envMapMode:Je&&O.mapping,envMapCubeUVHeight:Q,aoMap:Xe,lightMap:ke,bumpMap:dt,normalMap:mt,displacementMap:vt,emissiveMap:St,normalMapObjectSpace:mt&&x.normalMapType===rl,normalMapTangentSpace:mt&&x.normalMapType===Ra,packedNormalMap:mt&&x.normalMapType===Ra&&Qf(x.normalMap.format),metalnessMap:it,roughnessMap:ft,anisotropy:L,anisotropyMap:k,clearcoat:Ft,clearcoatMap:W,clearcoatNormalMap:ne,clearcoatRoughnessMap:re,dispersion:Ye,iridescence:S,iridescenceMap:q,iridescenceThicknessMap:$,sheen:p,sheenColorMap:ae,sheenRoughnessMap:Me,specularMap:ce,specularColorMap:oe,specularIntensityMap:Te,transmission:U,transmissionMap:Ae,thicknessMap:Ue,gradientMap:P,opaque:x.transparent===!1&&x.blending===Tn&&x.alphaToCoverage===!1,alphaMap:ie,alphaTest:J,alphaHash:le,combine:x.combine,mapUv:ot&&_(x.map.channel),aoMapUv:Xe&&_(x.aoMap.channel),lightMapUv:ke&&_(x.lightMap.channel),bumpMapUv:dt&&_(x.bumpMap.channel),normalMapUv:mt&&_(x.normalMap.channel),displacementMapUv:vt&&_(x.displacementMap.channel),emissiveMapUv:St&&_(x.emissiveMap.channel),metalnessMapUv:it&&_(x.metalnessMap.channel),roughnessMapUv:ft&&_(x.roughnessMap.channel),anisotropyMapUv:k&&_(x.anisotropyMap.channel),clearcoatMapUv:W&&_(x.clearcoatMap.channel),clearcoatNormalMapUv:ne&&_(x.clearcoatNormalMap.channel),clearcoatRoughnessMapUv:re&&_(x.clearcoatRoughnessMap.channel),iridescenceMapUv:q&&_(x.iridescenceMap.channel),iridescenceThicknessMapUv:$&&_(x.iridescenceThicknessMap.channel),sheenColorMapUv:ae&&_(x.sheenColorMap.channel),sheenRoughnessMapUv:Me&&_(x.sheenRoughnessMap.channel),specularMapUv:ce&&_(x.specularMap.channel),specularColorMapUv:oe&&_(x.specularColorMap.channel),specularIntensityMapUv:Te&&_(x.specularIntensityMap.channel),transmissionMapUv:Ae&&_(x.transmissionMap.channel),thicknessMapUv:Ue&&_(x.thicknessMap.channel),alphaMapUv:ie&&_(x.alphaMap.channel),vertexTangents:!!z.attributes.tangent&&(mt||L),vertexNormals:!!z.attributes.normal,vertexColors:x.vertexColors,vertexAlphas:x.vertexColors===!0&&!!z.attributes.color&&z.attributes.color.itemSize===4,pointsUvs:F.isPoints===!0&&!!z.attributes.uv&&(ot||ie),fog:!!Z,useFog:x.fog===!0,fogExp2:!!Z&&Z.isFogExp2,flatShading:x.wireframe===!1&&(x.flatShading===!0||z.attributes.normal===void 0&&mt===!1&&(x.isMeshLambertMaterial||x.isMeshPhongMaterial||x.isMeshStandardMaterial||x.isMeshPhysicalMaterial)),sizeAttenuation:x.sizeAttenuation===!0,logarithmicDepthBuffer:f,reversedDepthBuffer:Pe,skinning:F.isSkinnedMesh===!0,hasPositionAttribute:z.attributes.position!==void 0,morphTargets:z.morphAttributes.position!==void 0,morphNormals:z.morphAttributes.normal!==void 0,morphColors:z.morphAttributes.color!==void 0,morphTargetsCount:me,morphTextureStride:He,numDirLights:T.directional.length,numPointLights:T.point.length,numSpotLights:T.spot.length,numSpotLightMaps:T.spotLightMap.length,numRectAreaLights:T.rectArea.length,numHemiLights:T.hemi.length,numDirLightShadows:T.directionalShadowMap.length,numPointLightShadows:T.pointShadowMap.length,numSpotLightShadows:T.spotShadowMap.length,numSpotLightShadowsWithMaps:T.numSpotLightShadowsWithMaps,numLightProbes:T.numLightProbes,numLightProbeGrids:Y.length,numClippingPlanes:r.numPlanes,numClipIntersection:r.numIntersection,dithering:x.dithering,shadowMapEnabled:i.shadowMap.enabled&&I.length>0,shadowMapType:i.shadowMap.type,toneMapping:j,decodeVideoTexture:ot&&x.map.isVideoTexture===!0&&ze.getTransfer(x.map.colorSpace)===qe,decodeVideoTextureEmissive:St&&x.emissiveMap.isVideoTexture===!0&&ze.getTransfer(x.emissiveMap.colorSpace)===qe,premultipliedAlpha:x.premultipliedAlpha,doubleSided:x.side===qt,flipSided:x.side===Nt,useDepthPacking:x.depthPacking>=0,depthPacking:x.depthPacking||0,index0AttributeName:x.index0AttributeName,extensionClipCullDistance:pe&&x.extensions.clipCullDistance===!0&&t.has("WEBGL_clip_cull_distance"),extensionMultiDraw:(pe&&x.extensions.multiDraw===!0||Ee)&&t.has("WEBGL_multi_draw"),rendererExtensionParallelShaderCompile:t.has("KHR_parallel_shader_compile"),customProgramCacheKey:x.customProgramCacheKey()};return ye.vertexUv1s=c.has(1),ye.vertexUv2s=c.has(2),ye.vertexUv3s=c.has(3),c.clear(),ye}function m(x){let T=[];if(x.shaderID?T.push(x.shaderID):(T.push(x.customVertexShaderID),T.push(x.customFragmentShaderID)),x.defines!==void 0)for(let I in x.defines)T.push(I),T.push(x.defines[I]);return x.isRawShaderMaterial===!1&&(d(T,x),A(T,x),T.push(i.outputColorSpace)),T.push(x.customProgramCacheKey),T.join()}function d(x,T){x.push(T.precision),x.push(T.outputColorSpace),x.push(T.envMapMode),x.push(T.envMapCubeUVHeight),x.push(T.mapUv),x.push(T.alphaMapUv),x.push(T.lightMapUv),x.push(T.aoMapUv),x.push(T.bumpMapUv),x.push(T.normalMapUv),x.push(T.displacementMapUv),x.push(T.emissiveMapUv),x.push(T.metalnessMapUv),x.push(T.roughnessMapUv),x.push(T.anisotropyMapUv),x.push(T.clearcoatMapUv),x.push(T.clearcoatNormalMapUv),x.push(T.clearcoatRoughnessMapUv),x.push(T.iridescenceMapUv),x.push(T.iridescenceThicknessMapUv),x.push(T.sheenColorMapUv),x.push(T.sheenRoughnessMapUv),x.push(T.specularMapUv),x.push(T.specularColorMapUv),x.push(T.specularIntensityMapUv),x.push(T.transmissionMapUv),x.push(T.thicknessMapUv),x.push(T.combine),x.push(T.fogExp2),x.push(T.sizeAttenuation),x.push(T.morphTargetsCount),x.push(T.morphAttributeCount),x.push(T.numDirLights),x.push(T.numPointLights),x.push(T.numSpotLights),x.push(T.numSpotLightMaps),x.push(T.numHemiLights),x.push(T.numRectAreaLights),x.push(T.numDirLightShadows),x.push(T.numPointLightShadows),x.push(T.numSpotLightShadows),x.push(T.numSpotLightShadowsWithMaps),x.push(T.numLightProbes),x.push(T.shadowMapType),x.push(T.toneMapping),x.push(T.numClippingPlanes),x.push(T.numClipIntersection),x.push(T.depthPacking)}function A(x,T){a.disableAll(),T.instancing&&a.enable(0),T.instancingColor&&a.enable(1),T.instancingMorph&&a.enable(2),T.matcap&&a.enable(3),T.envMap&&a.enable(4),T.normalMapObjectSpace&&a.enable(5),T.normalMapTangentSpace&&a.enable(6),T.clearcoat&&a.enable(7),T.iridescence&&a.enable(8),T.alphaTest&&a.enable(9),T.vertexColors&&a.enable(10),T.vertexAlphas&&a.enable(11),T.vertexUv1s&&a.enable(12),T.vertexUv2s&&a.enable(13),T.vertexUv3s&&a.enable(14),T.vertexTangents&&a.enable(15),T.anisotropy&&a.enable(16),T.alphaHash&&a.enable(17),T.batching&&a.enable(18),T.dispersion&&a.enable(19),T.batchingColor&&a.enable(20),T.gradientMap&&a.enable(21),T.packedNormalMap&&a.enable(22),T.vertexNormals&&a.enable(23),x.push(a.mask),a.disableAll(),T.fog&&a.enable(0),T.useFog&&a.enable(1),T.flatShading&&a.enable(2),T.logarithmicDepthBuffer&&a.enable(3),T.reversedDepthBuffer&&a.enable(4),T.skinning&&a.enable(5),T.morphTargets&&a.enable(6),T.morphNormals&&a.enable(7),T.morphColors&&a.enable(8),T.premultipliedAlpha&&a.enable(9),T.shadowMapEnabled&&a.enable(10),T.doubleSided&&a.enable(11),T.flipSided&&a.enable(12),T.useDepthPacking&&a.enable(13),T.dithering&&a.enable(14),T.transmission&&a.enable(15),T.sheen&&a.enable(16),T.opaque&&a.enable(17),T.pointsUvs&&a.enable(18),T.decodeVideoTexture&&a.enable(19),T.decodeVideoTextureEmissive&&a.enable(20),T.alphaToCoverage&&a.enable(21),T.numLightProbeGrids>0&&a.enable(22),T.hasPositionAttribute&&a.enable(23),x.push(a.mask)}function C(x){let T=g[x.type],I;if(T){let R=gn[T];I=oi.clone(R.uniforms)}else I=x.uniforms;return I}function y(x,T){let I=u.get(T);return I!==void 0?++I.usedTimes:(I=new $f(i,T,x,s),l.push(I),u.set(T,I)),I}function E(x){if(--x.usedTimes===0){let T=l.indexOf(x);l[T]=l[l.length-1],l.pop(),u.delete(x.cacheKey),x.destroy()}}function b(x){o.remove(x)}function w(){o.dispose()}return{getParameters:M,getProgramCacheKey:m,getUniforms:C,acquireProgram:y,releaseProgram:E,releaseShaderCache:b,programs:l,dispose:w}}function ep(){let i=new WeakMap;function e(a){return i.has(a)}function t(a){let o=i.get(a);return o===void 0&&(o={},i.set(a,o)),o}function n(a){i.delete(a)}function s(a,o,c){i.get(a)[o]=c}function r(){i=new WeakMap}return{has:e,get:t,remove:n,update:s,dispose:r}}function tp(i,e){return i.groupOrder!==e.groupOrder?i.groupOrder-e.groupOrder:i.renderOrder!==e.renderOrder?i.renderOrder-e.renderOrder:i.material.id!==e.material.id?i.material.id-e.material.id:i.materialVariant!==e.materialVariant?i.materialVariant-e.materialVariant:i.z!==e.z?i.z-e.z:i.id-e.id}function Fl(i,e){return i.groupOrder!==e.groupOrder?i.groupOrder-e.groupOrder:i.renderOrder!==e.renderOrder?i.renderOrder-e.renderOrder:i.z!==e.z?e.z-i.z:i.id-e.id}function Ol(){let i=[],e=0,t=[],n=[],s=[];function r(){e=0,t.length=0,n.length=0,s.length=0}function a(h){let g=0;return h.isInstancedMesh&&(g+=2),h.isSkinnedMesh&&(g+=1),g}function o(h,g,_,M,m,d){let A=i[e];return A===void 0?(A={id:h.id,object:h,geometry:g,material:_,materialVariant:a(h),groupOrder:M,renderOrder:h.renderOrder,z:m,group:d},i[e]=A):(A.id=h.id,A.object=h,A.geometry=g,A.material=_,A.materialVariant=a(h),A.groupOrder=M,A.renderOrder=h.renderOrder,A.z=m,A.group=d),e++,A}function c(h,g,_,M,m,d){let A=o(h,g,_,M,m,d);_.transmission>0?n.push(A):_.transparent===!0?s.push(A):t.push(A)}function l(h,g,_,M,m,d){let A=o(h,g,_,M,m,d);_.transmission>0?n.unshift(A):_.transparent===!0?s.unshift(A):t.unshift(A)}function u(h,g,_){t.length>1&&t.sort(h||tp),n.length>1&&n.sort(g||Fl),s.length>1&&s.sort(g||Fl),_&&(t.reverse(),n.reverse(),s.reverse())}function f(){for(let h=e,g=i.length;h<g;h++){let _=i[h];if(_.id===null)break;_.id=null,_.object=null,_.geometry=null,_.material=null,_.group=null}}return{opaque:t,transmissive:n,transparent:s,init:r,push:c,unshift:l,finish:f,sort:u}}function np(){let i=new WeakMap;function e(n,s){let r=i.get(n),a;return r===void 0?(a=new Ol,i.set(n,[a])):s>=r.length?(a=new Ol,r.push(a)):a=r[s],a}function t(){i=new WeakMap}return{get:e,dispose:t}}function ip(){let i={};return{get:function(e){if(i[e.id]!==void 0)return i[e.id];let t;switch(e.type){case"DirectionalLight":t={direction:new N,color:new Le};break;case"SpotLight":t={position:new N,direction:new N,color:new Le,distance:0,coneCos:0,penumbraCos:0,decay:0};break;case"PointLight":t={position:new N,color:new Le,distance:0,decay:0};break;case"HemisphereLight":t={direction:new N,skyColor:new Le,groundColor:new Le};break;case"RectAreaLight":t={color:new Le,position:new N,halfWidth:new N,halfHeight:new N};break}return i[e.id]=t,t}}}function sp(){let i={};return{get:function(e){if(i[e.id]!==void 0)return i[e.id];let t;switch(e.type){case"DirectionalLight":t={shadowIntensity:1,shadowBias:0,shadowNormalBias:0,shadowRadius:1,shadowMapSize:new Re};break;case"SpotLight":t={shadowIntensity:1,shadowBias:0,shadowNormalBias:0,shadowRadius:1,shadowMapSize:new Re};break;case"PointLight":t={shadowIntensity:1,shadowBias:0,shadowNormalBias:0,shadowRadius:1,shadowMapSize:new Re,shadowCameraNear:1,shadowCameraFar:1e3};break}return i[e.id]=t,t}}}var rp=0;function ap(i,e){return(e.castShadow?2:0)-(i.castShadow?2:0)+(e.map?1:0)-(i.map?1:0)}function op(i){let e=new ip,t=sp(),n={version:0,hash:{directionalLength:-1,pointLength:-1,spotLength:-1,rectAreaLength:-1,hemiLength:-1,numDirectionalShadows:-1,numPointShadows:-1,numSpotShadows:-1,numSpotMaps:-1,numLightProbes:-1},ambient:[0,0,0],probe:[],directional:[],directionalShadow:[],directionalShadowMap:[],directionalShadowMatrix:[],spot:[],spotLightMap:[],spotShadow:[],spotShadowMap:[],spotLightMatrix:[],rectArea:[],rectAreaLTC1:null,rectAreaLTC2:null,point:[],pointShadow:[],pointShadowMap:[],pointShadowMatrix:[],hemi:[],numSpotLightShadowsWithMaps:0,numLightProbes:0};for(let l=0;l<9;l++)n.probe.push(new N);let s=new N,r=new at,a=new at;function o(l){let u=0,f=0,h=0;for(let T=0;T<9;T++)n.probe[T].set(0,0,0);let g=0,_=0,M=0,m=0,d=0,A=0,C=0,y=0,E=0,b=0,w=0;l.sort(ap);for(let T=0,I=l.length;T<I;T++){let R=l[T],F=R.color,Y=R.intensity,Z=R.distance,z=null;if(R.shadow&&R.shadow.map&&(R.shadow.map.texture.format===Yn?z=R.shadow.map.texture:z=R.shadow.map.depthTexture||R.shadow.map.texture),R.isAmbientLight)u+=F.r*Y,f+=F.g*Y,h+=F.b*Y;else if(R.isLightProbe){for(let X=0;X<9;X++)n.probe[X].addScaledVector(R.sh.coefficients[X],Y);w++}else if(R.isDirectionalLight){let X=e.get(R);if(X.color.copy(R.color).multiplyScalar(R.intensity),R.castShadow){let H=R.shadow,O=t.get(R);O.shadowIntensity=H.intensity,O.shadowBias=H.bias,O.shadowNormalBias=H.normalBias,O.shadowRadius=H.radius,O.shadowMapSize=H.mapSize,n.directionalShadow[g]=O,n.directionalShadowMap[g]=z,n.directionalShadowMatrix[g]=R.shadow.matrix,A++}n.directional[g]=X,g++}else if(R.isSpotLight){let X=e.get(R);X.position.setFromMatrixPosition(R.matrixWorld),X.color.copy(F).multiplyScalar(Y),X.distance=Z,X.coneCos=Math.cos(R.angle),X.penumbraCos=Math.cos(R.angle*(1-R.penumbra)),X.decay=R.decay,n.spot[M]=X;let H=R.shadow;if(R.map&&(n.spotLightMap[E]=R.map,E++,H.updateMatrices(R),R.castShadow&&b++),n.spotLightMatrix[M]=H.matrix,R.castShadow){let O=t.get(R);O.shadowIntensity=H.intensity,O.shadowBias=H.bias,O.shadowNormalBias=H.normalBias,O.shadowRadius=H.radius,O.shadowMapSize=H.mapSize,n.spotShadow[M]=O,n.spotShadowMap[M]=z,y++}M++}else if(R.isRectAreaLight){let X=e.get(R);X.color.copy(F).multiplyScalar(Y),X.halfWidth.set(R.width*.5,0,0),X.halfHeight.set(0,R.height*.5,0),n.rectArea[m]=X,m++}else if(R.isPointLight){let X=e.get(R);if(X.color.copy(R.color).multiplyScalar(R.intensity),X.distance=R.distance,X.decay=R.decay,R.castShadow){let H=R.shadow,O=t.get(R);O.shadowIntensity=H.intensity,O.shadowBias=H.bias,O.shadowNormalBias=H.normalBias,O.shadowRadius=H.radius,O.shadowMapSize=H.mapSize,O.shadowCameraNear=H.camera.near,O.shadowCameraFar=H.camera.far,n.pointShadow[_]=O,n.pointShadowMap[_]=z,n.pointShadowMatrix[_]=R.shadow.matrix,C++}n.point[_]=X,_++}else if(R.isHemisphereLight){let X=e.get(R);X.skyColor.copy(R.color).multiplyScalar(Y),X.groundColor.copy(R.groundColor).multiplyScalar(Y),n.hemi[d]=X,d++}}m>0&&(i.has("OES_texture_float_linear")===!0?(n.rectAreaLTC1=he.LTC_FLOAT_1,n.rectAreaLTC2=he.LTC_FLOAT_2):(n.rectAreaLTC1=he.LTC_HALF_1,n.rectAreaLTC2=he.LTC_HALF_2)),n.ambient[0]=u,n.ambient[1]=f,n.ambient[2]=h;let x=n.hash;(x.directionalLength!==g||x.pointLength!==_||x.spotLength!==M||x.rectAreaLength!==m||x.hemiLength!==d||x.numDirectionalShadows!==A||x.numPointShadows!==C||x.numSpotShadows!==y||x.numSpotMaps!==E||x.numLightProbes!==w)&&(n.directional.length=g,n.spot.length=M,n.rectArea.length=m,n.point.length=_,n.hemi.length=d,n.directionalShadow.length=A,n.directionalShadowMap.length=A,n.pointShadow.length=C,n.pointShadowMap.length=C,n.spotShadow.length=y,n.spotShadowMap.length=y,n.directionalShadowMatrix.length=A,n.pointShadowMatrix.length=C,n.spotLightMatrix.length=y+E-b,n.spotLightMap.length=E,n.numSpotLightShadowsWithMaps=b,n.numLightProbes=w,x.directionalLength=g,x.pointLength=_,x.spotLength=M,x.rectAreaLength=m,x.hemiLength=d,x.numDirectionalShadows=A,x.numPointShadows=C,x.numSpotShadows=y,x.numSpotMaps=E,x.numLightProbes=w,n.version=rp++)}function c(l,u){let f=0,h=0,g=0,_=0,M=0,m=u.matrixWorldInverse;for(let d=0,A=l.length;d<A;d++){let C=l[d];if(C.isDirectionalLight){let y=n.directional[f];y.direction.setFromMatrixPosition(C.matrixWorld),s.setFromMatrixPosition(C.target.matrixWorld),y.direction.sub(s),y.direction.transformDirection(m),f++}else if(C.isSpotLight){let y=n.spot[g];y.position.setFromMatrixPosition(C.matrixWorld),y.position.applyMatrix4(m),y.direction.setFromMatrixPosition(C.matrixWorld),s.setFromMatrixPosition(C.target.matrixWorld),y.direction.sub(s),y.direction.transformDirection(m),g++}else if(C.isRectAreaLight){let y=n.rectArea[_];y.position.setFromMatrixPosition(C.matrixWorld),y.position.applyMatrix4(m),a.identity(),r.copy(C.matrixWorld),r.premultiply(m),a.extractRotation(r),y.halfWidth.set(C.width*.5,0,0),y.halfHeight.set(0,C.height*.5,0),y.halfWidth.applyMatrix4(a),y.halfHeight.applyMatrix4(a),_++}else if(C.isPointLight){let y=n.point[h];y.position.setFromMatrixPosition(C.matrixWorld),y.position.applyMatrix4(m),h++}else if(C.isHemisphereLight){let y=n.hemi[M];y.direction.setFromMatrixPosition(C.matrixWorld),y.direction.transformDirection(m),M++}}}return{setup:o,setupView:c,state:n}}function Bl(i){let e=new op(i),t=[],n=[],s=[];function r(h){f.camera=h,t.length=0,n.length=0,s.length=0}function a(h){t.push(h)}function o(h){n.push(h)}function c(h){s.push(h)}function l(){e.setup(t)}function u(h){e.setupView(t,h)}let f={lightsArray:t,shadowsArray:n,lightProbeGridArray:s,camera:null,lights:e,transmissionRenderTarget:{},textureUnits:0};return{init:r,state:f,setupLights:l,setupLightsView:u,pushLight:a,pushShadow:o,pushLightProbeGrid:c}}function lp(i){let e=new WeakMap;function t(s,r=0){let a=e.get(s),o;return a===void 0?(o=new Bl(i),e.set(s,[o])):r>=a.length?(o=new Bl(i),a.push(o)):o=a[r],o}function n(){e=new WeakMap}return{get:t,dispose:n}}var cp=`void main() {
	gl_Position = vec4( position, 1.0 );
}`,hp=`uniform sampler2D shadow_pass;
uniform vec2 resolution;
uniform float radius;
void main() {
	const float samples = float( VSM_SAMPLES );
	float mean = 0.0;
	float squared_mean = 0.0;
	float uvStride = samples <= 1.0 ? 0.0 : 2.0 / ( samples - 1.0 );
	float uvStart = samples <= 1.0 ? 0.0 : - 1.0;
	for ( float i = 0.0; i < samples; i ++ ) {
		float uvOffset = uvStart + i * uvStride;
		#ifdef HORIZONTAL_PASS
			vec2 distribution = texture2D( shadow_pass, ( gl_FragCoord.xy + vec2( uvOffset, 0.0 ) * radius ) / resolution ).rg;
			mean += distribution.x;
			squared_mean += distribution.y * distribution.y + distribution.x * distribution.x;
		#else
			float depth = texture2D( shadow_pass, ( gl_FragCoord.xy + vec2( 0.0, uvOffset ) * radius ) / resolution ).r;
			mean += depth;
			squared_mean += depth * depth;
		#endif
	}
	mean = mean / samples;
	squared_mean = squared_mean / samples;
	float std_dev = sqrt( max( 0.0, squared_mean - mean * mean ) );
	gl_FragColor = vec4( mean, std_dev, 0.0, 1.0 );
}`,up=[new N(1,0,0),new N(-1,0,0),new N(0,1,0),new N(0,-1,0),new N(0,0,1),new N(0,0,-1)],dp=[new N(0,-1,0),new N(0,-1,0),new N(0,0,1),new N(0,0,-1),new N(0,-1,0),new N(0,-1,0)],zl=new at,Ts=new N,qa=new N;function fp(i,e,t){let n=new ts,s=new Re,r=new Re,a=new tt,o=new _r,c=new xr,l={},u=t.maxTextureSize,f={[bn]:Nt,[Nt]:bn,[qt]:qt},h=new ut({defines:{VSM_SAMPLES:8},uniforms:{shadow_pass:{value:null},resolution:{value:new Re},radius:{value:4}},vertexShader:cp,fragmentShader:hp}),g=h.clone();g.defines.HORIZONTAL_PASS=1;let _=new Tt;_.setAttribute("position",new Pt(new Float32Array([-1,-1,.5,3,-1,.5,-1,3,.5]),3));let M=new Et(_,h),m=this;this.enabled=!1,this.autoUpdate=!0,this.needsUpdate=!1,this.type=ds;let d=this.type;this.render=function(b,w,x){if(m.enabled===!1||m.autoUpdate===!1&&m.needsUpdate===!1||b.length===0)return;this.type===Fo&&(we("WebGLShadowMap: PCFSoftShadowMap has been deprecated. Using PCFShadowMap instead."),this.type=ds);let T=i.getRenderTarget(),I=i.getActiveCubeFace(),R=i.getActiveMipmapLevel(),F=i.state;F.setBlending(Yt),F.buffers.depth.getReversed()===!0?F.buffers.color.setClear(0,0,0,0):F.buffers.color.setClear(1,1,1,1),F.buffers.depth.setTest(!0),F.setScissorTest(!1);let Y=d!==this.type;Y&&w.traverse(function(Z){Z.material&&(Array.isArray(Z.material)?Z.material.forEach(z=>z.needsUpdate=!0):Z.material.needsUpdate=!0)});for(let Z=0,z=b.length;Z<z;Z++){let X=b[Z],H=X.shadow;if(H===void 0){we("WebGLShadowMap:",X,"has no shadow.");continue}if(H.autoUpdate===!1&&H.needsUpdate===!1)continue;s.copy(H.mapSize);let O=H.getFrameExtents();s.multiply(O),r.copy(H.mapSize),(s.x>u||s.y>u)&&(s.x>u&&(r.x=Math.floor(u/O.x),s.x=r.x*O.x,H.mapSize.x=r.x),s.y>u&&(r.y=Math.floor(u/O.y),s.y=r.y*O.y,H.mapSize.y=r.y));let Q=i.state.buffers.depth.getReversed();if(H.camera._reversedDepth=Q,H.map===null||Y===!0){if(H.map!==null&&(H.map.depthTexture!==null&&(H.map.depthTexture.dispose(),H.map.depthTexture=null),H.map.dispose()),this.type===Pi){if(X.isPointLight){we("WebGLShadowMap: VSM shadow maps are not supported for PointLights. Use PCF or BasicShadowMap instead.");continue}H.map=new gt(s.x,s.y,{format:Yn,type:It,minFilter:bt,magFilter:bt,generateMipmaps:!1}),H.map.texture.name=X.name+".shadowMap",H.map.depthTexture=new En(s.x,s.y,tn),H.map.depthTexture.name=X.name+".shadowMapDepth",H.map.depthTexture.format=un,H.map.depthTexture.compareFunction=null,H.map.depthTexture.minFilter=Mt,H.map.depthTexture.magFilter=Mt}else X.isPointLight?(H.map=new S0(s.x),H.map.depthTexture=new mr(s.x,en)):(H.map=new gt(s.x,s.y),H.map.depthTexture=new En(s.x,s.y,en)),H.map.depthTexture.name=X.name+".shadowMap",H.map.depthTexture.format=un,this.type===ds?(H.map.depthTexture.compareFunction=Q?x0:_0,H.map.depthTexture.minFilter=bt,H.map.depthTexture.magFilter=bt):(H.map.depthTexture.compareFunction=null,H.map.depthTexture.minFilter=Mt,H.map.depthTexture.magFilter=Mt);H.camera.updateProjectionMatrix()}let te=H.map.isWebGLCubeRenderTarget?6:1;for(let de=0;de<te;de++){if(H.map.isWebGLCubeRenderTarget)i.setRenderTarget(H.map,de),i.clear();else{de===0&&(i.setRenderTarget(H.map),i.clear());let me=H.getViewport(de);a.set(r.x*me.x,r.y*me.y,r.x*me.z,r.y*me.w),F.viewport(a)}if(X.isPointLight){let me=H.camera,He=H.matrix,nt=X.distance||me.far;nt!==me.far&&(me.far=nt,me.updateProjectionMatrix()),Ts.setFromMatrixPosition(X.matrixWorld),me.position.copy(Ts),qa.copy(me.position),qa.add(up[de]),me.up.copy(dp[de]),me.lookAt(qa),me.updateMatrixWorld(),He.makeTranslation(-Ts.x,-Ts.y,-Ts.z),zl.multiplyMatrices(me.projectionMatrix,me.matrixWorldInverse),H._frustum.setFromProjectionMatrix(zl,me.coordinateSystem,me.reversedDepth)}else H.updateMatrices(X);n=H.getFrustum(),y(w,x,H.camera,X,this.type)}H.isPointLightShadow!==!0&&this.type===Pi&&A(H,x),H.needsUpdate=!1}d=this.type,m.needsUpdate=!1,i.setRenderTarget(T,I,R)};function A(b,w){let x=e.update(M);h.defines.VSM_SAMPLES!==b.blurSamples&&(h.defines.VSM_SAMPLES=b.blurSamples,g.defines.VSM_SAMPLES=b.blurSamples,h.needsUpdate=!0,g.needsUpdate=!0),b.mapPass===null&&(b.mapPass=new gt(s.x,s.y,{format:Yn,type:It})),h.uniforms.shadow_pass.value=b.map.depthTexture,h.uniforms.resolution.value=b.mapSize,h.uniforms.radius.value=b.radius,i.setRenderTarget(b.mapPass),i.clear(),i.renderBufferDirect(w,null,x,h,M,null),g.uniforms.shadow_pass.value=b.mapPass.texture,g.uniforms.resolution.value=b.mapSize,g.uniforms.radius.value=b.radius,i.setRenderTarget(b.map),i.clear(),i.renderBufferDirect(w,null,x,g,M,null)}function C(b,w,x,T){let I=null,R=x.isPointLight===!0?b.customDistanceMaterial:b.customDepthMaterial;if(R!==void 0)I=R;else if(I=x.isPointLight===!0?c:o,i.localClippingEnabled&&w.clipShadows===!0&&Array.isArray(w.clippingPlanes)&&w.clippingPlanes.length!==0||w.displacementMap&&w.displacementScale!==0||w.alphaMap&&w.alphaTest>0||w.map&&w.alphaTest>0||w.alphaToCoverage===!0){let F=I.uuid,Y=w.uuid,Z=l[F];Z===void 0&&(Z={},l[F]=Z);let z=Z[Y];z===void 0&&(z=I.clone(),Z[Y]=z,w.addEventListener("dispose",E)),I=z}if(I.visible=w.visible,I.wireframe=w.wireframe,T===Pi?I.side=w.shadowSide!==null?w.shadowSide:w.side:I.side=w.shadowSide!==null?w.shadowSide:f[w.side],I.alphaMap=w.alphaMap,I.alphaTest=w.alphaToCoverage===!0?.5:w.alphaTest,I.map=w.map,I.clipShadows=w.clipShadows,I.clippingPlanes=w.clippingPlanes,I.clipIntersection=w.clipIntersection,I.displacementMap=w.displacementMap,I.displacementScale=w.displacementScale,I.displacementBias=w.displacementBias,I.wireframeLinewidth=w.wireframeLinewidth,I.linewidth=w.linewidth,x.isPointLight===!0&&I.isMeshDistanceMaterial===!0){let F=i.properties.get(I);F.light=x}return I}function y(b,w,x,T,I){if(b.visible===!1)return;if(b.layers.test(w.layers)&&(b.isMesh||b.isLine||b.isPoints)&&(b.castShadow||b.receiveShadow&&I===Pi)&&(!b.frustumCulled||n.intersectsObject(b))){b.modelViewMatrix.multiplyMatrices(x.matrixWorldInverse,b.matrixWorld);let Y=e.update(b),Z=b.material;if(Array.isArray(Z)){let z=Y.groups;for(let X=0,H=z.length;X<H;X++){let O=z[X],Q=Z[O.materialIndex];if(Q&&Q.visible){let te=C(b,Q,T,I);b.onBeforeShadow(i,b,w,x,Y,te,O),i.renderBufferDirect(x,null,Y,te,b,O),b.onAfterShadow(i,b,w,x,Y,te,O)}}}else if(Z.visible){let z=C(b,Z,T,I);b.onBeforeShadow(i,b,w,x,Y,z,null),i.renderBufferDirect(x,null,Y,z,b,null),b.onAfterShadow(i,b,w,x,Y,z,null)}}let F=b.children;for(let Y=0,Z=F.length;Y<Z;Y++)y(F[Y],w,x,T,I)}function E(b){b.target.removeEventListener("dispose",E);for(let x in l){let T=l[x],I=b.target.uuid;I in T&&(T[I].dispose(),delete T[I])}}}function pp(i,e){function t(){let P=!1,ie=new tt,J=null,le=new tt(0,0,0,0);return{setMask:function(pe){J!==pe&&!P&&(i.colorMask(pe,pe,pe,pe),J=pe)},setLocked:function(pe){P=pe},setClear:function(pe,j,ye,xe,st){st===!0&&(pe*=xe,j*=xe,ye*=xe),ie.set(pe,j,ye,xe),le.equals(ie)===!1&&(i.clearColor(pe,j,ye,xe),le.copy(ie))},reset:function(){P=!1,J=null,le.set(-1,0,0,0)}}}function n(){let P=!1,ie=!1,J=null,le=null,pe=null;return{setReversed:function(j){if(ie!==j){let ye=e.get("EXT_clip_control");j?ye.clipControlEXT(ye.LOWER_LEFT_EXT,ye.ZERO_TO_ONE_EXT):ye.clipControlEXT(ye.LOWER_LEFT_EXT,ye.NEGATIVE_ONE_TO_ONE_EXT),ie=j;let xe=pe;pe=null,this.setClear(xe)}},getReversed:function(){return ie},setTest:function(j){j?ee(i.DEPTH_TEST):Pe(i.DEPTH_TEST)},setMask:function(j){J!==j&&!P&&(i.depthMask(j),J=j)},setFunc:function(j){if(ie&&(j=ml[j]),le!==j){switch(j){case er:i.depthFunc(i.NEVER);break;case tr:i.depthFunc(i.ALWAYS);break;case nr:i.depthFunc(i.LESS);break;case ni:i.depthFunc(i.LEQUAL);break;case ir:i.depthFunc(i.EQUAL);break;case sr:i.depthFunc(i.GEQUAL);break;case rr:i.depthFunc(i.GREATER);break;case ar:i.depthFunc(i.NOTEQUAL);break;default:i.depthFunc(i.LEQUAL)}le=j}},setLocked:function(j){P=j},setClear:function(j){pe!==j&&(pe=j,ie&&(j=1-j),i.clearDepth(j))},reset:function(){P=!1,J=null,le=null,pe=null,ie=!1}}}function s(){let P=!1,ie=null,J=null,le=null,pe=null,j=null,ye=null,xe=null,st=null;return{setTest:function(Qe){P||(Qe?ee(i.STENCIL_TEST):Pe(i.STENCIL_TEST))},setMask:function(Qe){ie!==Qe&&!P&&(i.stencilMask(Qe),ie=Qe)},setFunc:function(Qe,sn,rn){(J!==Qe||le!==sn||pe!==rn)&&(i.stencilFunc(Qe,sn,rn),J=Qe,le=sn,pe=rn)},setOp:function(Qe,sn,rn){(j!==Qe||ye!==sn||xe!==rn)&&(i.stencilOp(Qe,sn,rn),j=Qe,ye=sn,xe=rn)},setLocked:function(Qe){P=Qe},setClear:function(Qe){st!==Qe&&(i.clearStencil(Qe),st=Qe)},reset:function(){P=!1,ie=null,J=null,le=null,pe=null,j=null,ye=null,xe=null,st=null}}}let r=new t,a=new n,o=new s,c=new WeakMap,l=new WeakMap,u={},f={},h={},g=new WeakMap,_=[],M=null,m=!1,d=null,A=null,C=null,y=null,E=null,b=null,w=null,x=new Le(0,0,0),T=0,I=!1,R=null,F=null,Y=null,Z=null,z=null,X=i.getParameter(i.MAX_COMBINED_TEXTURE_IMAGE_UNITS),H=!1,O=0,Q=i.getParameter(i.VERSION);Q.indexOf("WebGL")!==-1?(O=parseFloat(/^WebGL (\d)/.exec(Q)[1]),H=O>=1):Q.indexOf("OpenGL ES")!==-1&&(O=parseFloat(/^OpenGL ES (\d)/.exec(Q)[1]),H=O>=2);let te=null,de={},me=i.getParameter(i.SCISSOR_BOX),He=i.getParameter(i.VIEWPORT),nt=new tt().fromArray(me),We=new tt().fromArray(He);function K(P,ie,J,le){let pe=new Uint8Array(4),j=i.createTexture();i.bindTexture(P,j),i.texParameteri(P,i.TEXTURE_MIN_FILTER,i.NEAREST),i.texParameteri(P,i.TEXTURE_MAG_FILTER,i.NEAREST);for(let ye=0;ye<J;ye++)P===i.TEXTURE_3D||P===i.TEXTURE_2D_ARRAY?i.texImage3D(ie,0,i.RGBA,1,1,le,0,i.RGBA,i.UNSIGNED_BYTE,pe):i.texImage2D(ie+ye,0,i.RGBA,1,1,0,i.RGBA,i.UNSIGNED_BYTE,pe);return j}let se={};se[i.TEXTURE_2D]=K(i.TEXTURE_2D,i.TEXTURE_2D,1),se[i.TEXTURE_CUBE_MAP]=K(i.TEXTURE_CUBE_MAP,i.TEXTURE_CUBE_MAP_POSITIVE_X,6),se[i.TEXTURE_2D_ARRAY]=K(i.TEXTURE_2D_ARRAY,i.TEXTURE_2D_ARRAY,1,1),se[i.TEXTURE_3D]=K(i.TEXTURE_3D,i.TEXTURE_3D,1,1),r.setClear(0,0,0,1),a.setClear(1),o.setClear(0),ee(i.DEPTH_TEST),a.setFunc(ni),dt(!1),mt(ha),ee(i.CULL_FACE),Xe(Yt);function ee(P){u[P]!==!0&&(i.enable(P),u[P]=!0)}function Pe(P){u[P]!==!1&&(i.disable(P),u[P]=!1)}function De(P,ie){return h[P]!==ie?(i.bindFramebuffer(P,ie),h[P]=ie,P===i.DRAW_FRAMEBUFFER&&(h[i.FRAMEBUFFER]=ie),P===i.FRAMEBUFFER&&(h[i.DRAW_FRAMEBUFFER]=ie),!0):!1}function Ee(P,ie){let J=_,le=!1;if(P){J=g.get(ie),J===void 0&&(J=[],g.set(ie,J));let pe=P.textures;if(J.length!==pe.length||J[0]!==i.COLOR_ATTACHMENT0){for(let j=0,ye=pe.length;j<ye;j++)J[j]=i.COLOR_ATTACHMENT0+j;J.length=pe.length,le=!0}}else J[0]!==i.BACK&&(J[0]=i.BACK,le=!0);le&&i.drawBuffers(J)}function ot(P){return M!==P?(i.useProgram(P),M=P,!0):!1}let Be={[On]:i.FUNC_ADD,[Bo]:i.FUNC_SUBTRACT,[zo]:i.FUNC_REVERSE_SUBTRACT};Be[Vo]=i.MIN,Be[ko]=i.MAX;let Je={[Go]:i.ZERO,[Ho]:i.ONE,[Wo]:i.SRC_COLOR,[Qs]:i.SRC_ALPHA,[$o]:i.SRC_ALPHA_SATURATE,[Zo]:i.DST_COLOR,[qo]:i.DST_ALPHA,[Xo]:i.ONE_MINUS_SRC_COLOR,[js]:i.ONE_MINUS_SRC_ALPHA,[Jo]:i.ONE_MINUS_DST_COLOR,[Yo]:i.ONE_MINUS_DST_ALPHA,[Ko]:i.CONSTANT_COLOR,[Qo]:i.ONE_MINUS_CONSTANT_COLOR,[jo]:i.CONSTANT_ALPHA,[el]:i.ONE_MINUS_CONSTANT_ALPHA};function Xe(P,ie,J,le,pe,j,ye,xe,st,Qe){if(P===Yt){m===!0&&(Pe(i.BLEND),m=!1);return}if(m===!1&&(ee(i.BLEND),m=!0),P!==Oo){if(P!==d||Qe!==I){if((A!==On||E!==On)&&(i.blendEquation(i.FUNC_ADD),A=On,E=On),Qe)switch(P){case Tn:i.blendFuncSeparate(i.ONE,i.ONE_MINUS_SRC_ALPHA,i.ONE,i.ONE_MINUS_SRC_ALPHA);break;case fs:i.blendFunc(i.ONE,i.ONE);break;case ua:i.blendFuncSeparate(i.ZERO,i.ONE_MINUS_SRC_COLOR,i.ZERO,i.ONE);break;case da:i.blendFuncSeparate(i.DST_COLOR,i.ONE_MINUS_SRC_ALPHA,i.ZERO,i.ONE);break;default:Ce("WebGLState: Invalid blending: ",P);break}else switch(P){case Tn:i.blendFuncSeparate(i.SRC_ALPHA,i.ONE_MINUS_SRC_ALPHA,i.ONE,i.ONE_MINUS_SRC_ALPHA);break;case fs:i.blendFuncSeparate(i.SRC_ALPHA,i.ONE,i.ONE,i.ONE);break;case ua:Ce("WebGLState: SubtractiveBlending requires material.premultipliedAlpha = true");break;case da:Ce("WebGLState: MultiplyBlending requires material.premultipliedAlpha = true");break;default:Ce("WebGLState: Invalid blending: ",P);break}C=null,y=null,b=null,w=null,x.set(0,0,0),T=0,d=P,I=Qe}return}pe=pe||ie,j=j||J,ye=ye||le,(ie!==A||pe!==E)&&(i.blendEquationSeparate(Be[ie],Be[pe]),A=ie,E=pe),(J!==C||le!==y||j!==b||ye!==w)&&(i.blendFuncSeparate(Je[J],Je[le],Je[j],Je[ye]),C=J,y=le,b=j,w=ye),(xe.equals(x)===!1||st!==T)&&(i.blendColor(xe.r,xe.g,xe.b,st),x.copy(xe),T=st),d=P,I=!1}function ke(P,ie){P.side===qt?Pe(i.CULL_FACE):ee(i.CULL_FACE);let J=P.side===Nt;ie&&(J=!J),dt(J),P.blending===Tn&&P.transparent===!1?Xe(Yt):Xe(P.blending,P.blendEquation,P.blendSrc,P.blendDst,P.blendEquationAlpha,P.blendSrcAlpha,P.blendDstAlpha,P.blendColor,P.blendAlpha,P.premultipliedAlpha),a.setFunc(P.depthFunc),a.setTest(P.depthTest),a.setMask(P.depthWrite),r.setMask(P.colorWrite);let le=P.stencilWrite;o.setTest(le),le&&(o.setMask(P.stencilWriteMask),o.setFunc(P.stencilFunc,P.stencilRef,P.stencilFuncMask),o.setOp(P.stencilFail,P.stencilZFail,P.stencilZPass)),St(P.polygonOffset,P.polygonOffsetFactor,P.polygonOffsetUnits),P.alphaToCoverage===!0?ee(i.SAMPLE_ALPHA_TO_COVERAGE):Pe(i.SAMPLE_ALPHA_TO_COVERAGE)}function dt(P){R!==P&&(P?i.frontFace(i.CW):i.frontFace(i.CCW),R=P)}function mt(P){P!==Uo?(ee(i.CULL_FACE),P!==F&&(P===ha?i.cullFace(i.BACK):P===No?i.cullFace(i.FRONT):i.cullFace(i.FRONT_AND_BACK))):Pe(i.CULL_FACE),F=P}function vt(P){P!==Y&&(H&&i.lineWidth(P),Y=P)}function St(P,ie,J){P?(ee(i.POLYGON_OFFSET_FILL),(Z!==ie||z!==J)&&(Z=ie,z=J,a.getReversed()&&(ie=-ie),i.polygonOffset(ie,J))):Pe(i.POLYGON_OFFSET_FILL)}function it(P){P?ee(i.SCISSOR_TEST):Pe(i.SCISSOR_TEST)}function ft(P){P===void 0&&(P=i.TEXTURE0+X-1),te!==P&&(i.activeTexture(P),te=P)}function L(P,ie,J){J===void 0&&(te===null?J=i.TEXTURE0+X-1:J=te);let le=de[J];le===void 0&&(le={type:void 0,texture:void 0},de[J]=le),(le.type!==P||le.texture!==ie)&&(te!==J&&(i.activeTexture(J),te=J),i.bindTexture(P,ie||se[P]),le.type=P,le.texture=ie)}function Ft(){let P=de[te];P!==void 0&&P.type!==void 0&&(i.bindTexture(P.type,null),P.type=void 0,P.texture=void 0)}function Ye(){try{i.compressedTexImage2D(...arguments)}catch(P){Ce("WebGLState:",P)}}function S(){try{i.compressedTexImage3D(...arguments)}catch(P){Ce("WebGLState:",P)}}function p(){try{i.texSubImage2D(...arguments)}catch(P){Ce("WebGLState:",P)}}function U(){try{i.texSubImage3D(...arguments)}catch(P){Ce("WebGLState:",P)}}function k(){try{i.compressedTexSubImage2D(...arguments)}catch(P){Ce("WebGLState:",P)}}function W(){try{i.compressedTexSubImage3D(...arguments)}catch(P){Ce("WebGLState:",P)}}function ne(){try{i.texStorage2D(...arguments)}catch(P){Ce("WebGLState:",P)}}function re(){try{i.texStorage3D(...arguments)}catch(P){Ce("WebGLState:",P)}}function q(){try{i.texImage2D(...arguments)}catch(P){Ce("WebGLState:",P)}}function $(){try{i.texImage3D(...arguments)}catch(P){Ce("WebGLState:",P)}}function ae(P){return f[P]!==void 0?f[P]:i.getParameter(P)}function Me(P,ie){f[P]!==ie&&(i.pixelStorei(P,ie),f[P]=ie)}function ce(P){nt.equals(P)===!1&&(i.scissor(P.x,P.y,P.z,P.w),nt.copy(P))}function oe(P){We.equals(P)===!1&&(i.viewport(P.x,P.y,P.z,P.w),We.copy(P))}function Te(P,ie){let J=l.get(ie);J===void 0&&(J=new WeakMap,l.set(ie,J));let le=J.get(P);le===void 0&&(le=i.getUniformBlockIndex(ie,P.name),J.set(P,le))}function Ae(P,ie){let le=l.get(ie).get(P);c.get(ie)!==le&&(i.uniformBlockBinding(ie,le,P.__bindingPointIndex),c.set(ie,le))}function Ue(){i.disable(i.BLEND),i.disable(i.CULL_FACE),i.disable(i.DEPTH_TEST),i.disable(i.POLYGON_OFFSET_FILL),i.disable(i.SCISSOR_TEST),i.disable(i.STENCIL_TEST),i.disable(i.SAMPLE_ALPHA_TO_COVERAGE),i.blendEquation(i.FUNC_ADD),i.blendFunc(i.ONE,i.ZERO),i.blendFuncSeparate(i.ONE,i.ZERO,i.ONE,i.ZERO),i.blendColor(0,0,0,0),i.colorMask(!0,!0,!0,!0),i.clearColor(0,0,0,0),i.depthMask(!0),i.depthFunc(i.LESS),a.setReversed(!1),i.clearDepth(1),i.stencilMask(4294967295),i.stencilFunc(i.ALWAYS,0,4294967295),i.stencilOp(i.KEEP,i.KEEP,i.KEEP),i.clearStencil(0),i.cullFace(i.BACK),i.frontFace(i.CCW),i.polygonOffset(0,0),i.activeTexture(i.TEXTURE0),i.bindFramebuffer(i.FRAMEBUFFER,null),i.bindFramebuffer(i.DRAW_FRAMEBUFFER,null),i.bindFramebuffer(i.READ_FRAMEBUFFER,null),i.useProgram(null),i.lineWidth(1),i.scissor(0,0,i.canvas.width,i.canvas.height),i.viewport(0,0,i.canvas.width,i.canvas.height),i.pixelStorei(i.PACK_ALIGNMENT,4),i.pixelStorei(i.UNPACK_ALIGNMENT,4),i.pixelStorei(i.UNPACK_FLIP_Y_WEBGL,!1),i.pixelStorei(i.UNPACK_PREMULTIPLY_ALPHA_WEBGL,!1),i.pixelStorei(i.UNPACK_COLORSPACE_CONVERSION_WEBGL,i.BROWSER_DEFAULT_WEBGL),i.pixelStorei(i.PACK_ROW_LENGTH,0),i.pixelStorei(i.PACK_SKIP_PIXELS,0),i.pixelStorei(i.PACK_SKIP_ROWS,0),i.pixelStorei(i.UNPACK_ROW_LENGTH,0),i.pixelStorei(i.UNPACK_IMAGE_HEIGHT,0),i.pixelStorei(i.UNPACK_SKIP_PIXELS,0),i.pixelStorei(i.UNPACK_SKIP_ROWS,0),i.pixelStorei(i.UNPACK_SKIP_IMAGES,0),u={},f={},te=null,de={},h={},g=new WeakMap,_=[],M=null,m=!1,d=null,A=null,C=null,y=null,E=null,b=null,w=null,x=new Le(0,0,0),T=0,I=!1,R=null,F=null,Y=null,Z=null,z=null,nt.set(0,0,i.canvas.width,i.canvas.height),We.set(0,0,i.canvas.width,i.canvas.height),r.reset(),a.reset(),o.reset()}return{buffers:{color:r,depth:a,stencil:o},enable:ee,disable:Pe,bindFramebuffer:De,drawBuffers:Ee,useProgram:ot,setBlending:Xe,setMaterial:ke,setFlipSided:dt,setCullFace:mt,setLineWidth:vt,setPolygonOffset:St,setScissorTest:it,activeTexture:ft,bindTexture:L,unbindTexture:Ft,compressedTexImage2D:Ye,compressedTexImage3D:S,texImage2D:q,texImage3D:$,pixelStorei:Me,getParameter:ae,updateUBOMapping:Te,uniformBlockBinding:Ae,texStorage2D:ne,texStorage3D:re,texSubImage2D:p,texSubImage3D:U,compressedTexSubImage2D:k,compressedTexSubImage3D:W,scissor:ce,viewport:oe,reset:Ue}}function mp(i,e,t,n,s,r,a){let o=e.has("WEBGL_multisampled_render_to_texture")?e.get("WEBGL_multisampled_render_to_texture"):null,c=typeof navigator>"u"?!1:/OculusBrowser/g.test(navigator.userAgent),l=new Re,u=new WeakMap,f=new Set,h,g=new WeakMap,_=!1;try{_=typeof OffscreenCanvas<"u"&&new OffscreenCanvas(1,1).getContext("2d")!==null}catch{}function M(S,p){return _?new OffscreenCanvas(S,p):Zi("canvas")}function m(S,p,U){let k=1,W=Ye(S);if((W.width>U||W.height>U)&&(k=U/Math.max(W.width,W.height)),k<1)if(typeof HTMLImageElement<"u"&&S instanceof HTMLImageElement||typeof HTMLCanvasElement<"u"&&S instanceof HTMLCanvasElement||typeof ImageBitmap<"u"&&S instanceof ImageBitmap||typeof VideoFrame<"u"&&S instanceof VideoFrame){let ne=Math.floor(k*W.width),re=Math.floor(k*W.height);h===void 0&&(h=M(ne,re));let q=p?M(ne,re):h;return q.width=ne,q.height=re,q.getContext("2d").drawImage(S,0,0,ne,re),we("WebGLRenderer: Texture has been resized from ("+W.width+"x"+W.height+") to ("+ne+"x"+re+")."),q}else return"data"in S&&we("WebGLRenderer: Image in DataTexture is too big ("+W.width+"x"+W.height+")."),S;return S}function d(S){return S.generateMipmaps}function A(S){i.generateMipmap(S)}function C(S){return S.isWebGLCubeRenderTarget?i.TEXTURE_CUBE_MAP:S.isWebGL3DRenderTarget?i.TEXTURE_3D:S.isWebGLArrayRenderTarget||S.isCompressedArrayTexture?i.TEXTURE_2D_ARRAY:i.TEXTURE_2D}function y(S,p,U,k,W,ne=!1){if(S!==null){if(i[S]!==void 0)return i[S];we("WebGLRenderer: Attempt to use non-existing WebGL internal format '"+S+"'")}let re;k&&(re=e.get("EXT_texture_norm16"),re||we("WebGLRenderer: Unable to use normalized textures without EXT_texture_norm16 extension"));let q=p;if(p===i.RED&&(U===i.FLOAT&&(q=i.R32F),U===i.HALF_FLOAT&&(q=i.R16F),U===i.UNSIGNED_BYTE&&(q=i.R8),U===i.UNSIGNED_SHORT&&re&&(q=re.R16_EXT),U===i.SHORT&&re&&(q=re.R16_SNORM_EXT)),p===i.RED_INTEGER&&(U===i.UNSIGNED_BYTE&&(q=i.R8UI),U===i.UNSIGNED_SHORT&&(q=i.R16UI),U===i.UNSIGNED_INT&&(q=i.R32UI),U===i.BYTE&&(q=i.R8I),U===i.SHORT&&(q=i.R16I),U===i.INT&&(q=i.R32I)),p===i.RG&&(U===i.FLOAT&&(q=i.RG32F),U===i.HALF_FLOAT&&(q=i.RG16F),U===i.UNSIGNED_BYTE&&(q=i.RG8),U===i.UNSIGNED_SHORT&&re&&(q=re.RG16_EXT),U===i.SHORT&&re&&(q=re.RG16_SNORM_EXT)),p===i.RG_INTEGER&&(U===i.UNSIGNED_BYTE&&(q=i.RG8UI),U===i.UNSIGNED_SHORT&&(q=i.RG16UI),U===i.UNSIGNED_INT&&(q=i.RG32UI),U===i.BYTE&&(q=i.RG8I),U===i.SHORT&&(q=i.RG16I),U===i.INT&&(q=i.RG32I)),p===i.RGB_INTEGER&&(U===i.UNSIGNED_BYTE&&(q=i.RGB8UI),U===i.UNSIGNED_SHORT&&(q=i.RGB16UI),U===i.UNSIGNED_INT&&(q=i.RGB32UI),U===i.BYTE&&(q=i.RGB8I),U===i.SHORT&&(q=i.RGB16I),U===i.INT&&(q=i.RGB32I)),p===i.RGBA_INTEGER&&(U===i.UNSIGNED_BYTE&&(q=i.RGBA8UI),U===i.UNSIGNED_SHORT&&(q=i.RGBA16UI),U===i.UNSIGNED_INT&&(q=i.RGBA32UI),U===i.BYTE&&(q=i.RGBA8I),U===i.SHORT&&(q=i.RGBA16I),U===i.INT&&(q=i.RGBA32I)),p===i.RGB&&(U===i.UNSIGNED_SHORT&&re&&(q=re.RGB16_EXT),U===i.SHORT&&re&&(q=re.RGB16_SNORM_EXT),U===i.UNSIGNED_INT_5_9_9_9_REV&&(q=i.RGB9_E5),U===i.UNSIGNED_INT_10F_11F_11F_REV&&(q=i.R11F_G11F_B10F)),p===i.RGBA){let $=ne?qi:ze.getTransfer(W);U===i.FLOAT&&(q=i.RGBA32F),U===i.HALF_FLOAT&&(q=i.RGBA16F),U===i.UNSIGNED_BYTE&&(q=$===qe?i.SRGB8_ALPHA8:i.RGBA8),U===i.UNSIGNED_SHORT&&re&&(q=re.RGBA16_EXT),U===i.SHORT&&re&&(q=re.RGBA16_SNORM_EXT),U===i.UNSIGNED_SHORT_4_4_4_4&&(q=i.RGBA4),U===i.UNSIGNED_SHORT_5_5_5_1&&(q=i.RGB5_A1)}return(q===i.R16F||q===i.R32F||q===i.RG16F||q===i.RG32F||q===i.RGBA16F||q===i.RGBA32F)&&e.get("EXT_color_buffer_float"),q}function E(S,p){let U;return S?p===null||p===en||p===Li?U=i.DEPTH24_STENCIL8:p===tn?U=i.DEPTH32F_STENCIL8:p===Ii&&(U=i.DEPTH24_STENCIL8,we("DepthTexture: 16 bit depth attachment is not supported with stencil. Using 24-bit attachment.")):p===null||p===en||p===Li?U=i.DEPTH_COMPONENT24:p===tn?U=i.DEPTH_COMPONENT32F:p===Ii&&(U=i.DEPTH_COMPONENT16),U}function b(S,p){return d(S)===!0||S.isFramebufferTexture&&S.minFilter!==Mt&&S.minFilter!==bt?Math.log2(Math.max(p.width,p.height))+1:S.mipmaps!==void 0&&S.mipmaps.length>0?S.mipmaps.length:S.isCompressedTexture&&Array.isArray(S.image)?p.mipmaps.length:1}function w(S){let p=S.target;p.removeEventListener("dispose",w),T(p),p.isVideoTexture&&u.delete(p),p.isHTMLTexture&&f.delete(p)}function x(S){let p=S.target;p.removeEventListener("dispose",x),R(p)}function T(S){let p=n.get(S);if(p.__webglInit===void 0)return;let U=S.source,k=g.get(U);if(k){let W=k[p.__cacheKey];W.usedTimes--,W.usedTimes===0&&I(S),Object.keys(k).length===0&&g.delete(U)}n.remove(S)}function I(S){let p=n.get(S);i.deleteTexture(p.__webglTexture);let U=S.source,k=g.get(U);delete k[p.__cacheKey],a.memory.textures--}function R(S){let p=n.get(S);if(S.depthTexture&&(S.depthTexture.dispose(),n.remove(S.depthTexture)),S.isWebGLCubeRenderTarget)for(let k=0;k<6;k++){if(Array.isArray(p.__webglFramebuffer[k]))for(let W=0;W<p.__webglFramebuffer[k].length;W++)i.deleteFramebuffer(p.__webglFramebuffer[k][W]);else i.deleteFramebuffer(p.__webglFramebuffer[k]);p.__webglDepthbuffer&&i.deleteRenderbuffer(p.__webglDepthbuffer[k])}else{if(Array.isArray(p.__webglFramebuffer))for(let k=0;k<p.__webglFramebuffer.length;k++)i.deleteFramebuffer(p.__webglFramebuffer[k]);else i.deleteFramebuffer(p.__webglFramebuffer);if(p.__webglDepthbuffer&&i.deleteRenderbuffer(p.__webglDepthbuffer),p.__webglMultisampledFramebuffer&&i.deleteFramebuffer(p.__webglMultisampledFramebuffer),p.__webglColorRenderbuffer)for(let k=0;k<p.__webglColorRenderbuffer.length;k++)p.__webglColorRenderbuffer[k]&&i.deleteRenderbuffer(p.__webglColorRenderbuffer[k]);p.__webglDepthRenderbuffer&&i.deleteRenderbuffer(p.__webglDepthRenderbuffer)}let U=S.textures;for(let k=0,W=U.length;k<W;k++){let ne=n.get(U[k]);ne.__webglTexture&&(i.deleteTexture(ne.__webglTexture),a.memory.textures--),n.remove(U[k])}n.remove(S)}let F=0;function Y(){F=0}function Z(){return F}function z(S){F=S}function X(){let S=F;return S>=s.maxTextures&&we("WebGLTextures: Trying to use "+S+" texture units while this GPU supports only "+s.maxTextures),F+=1,S}function H(S){let p=[];return p.push(S.wrapS),p.push(S.wrapT),p.push(S.wrapR||0),p.push(S.magFilter),p.push(S.minFilter),p.push(S.anisotropy),p.push(S.internalFormat),p.push(S.format),p.push(S.type),p.push(S.generateMipmaps),p.push(S.premultiplyAlpha),p.push(S.flipY),p.push(S.unpackAlignment),p.push(S.colorSpace),p.join()}function O(S,p){let U=n.get(S);if(S.isVideoTexture&&L(S),S.isRenderTargetTexture===!1&&S.isExternalTexture!==!0&&S.version>0&&U.__version!==S.version){let k=S.image;if(k===null)we("WebGLRenderer: Texture marked for update but no image data found.");else if(k.complete===!1)we("WebGLRenderer: Texture marked for update but image is incomplete");else{Pe(U,S,p);return}}else S.isExternalTexture&&(U.__webglTexture=S.sourceTexture?S.sourceTexture:null);t.bindTexture(i.TEXTURE_2D,U.__webglTexture,i.TEXTURE0+p)}function Q(S,p){let U=n.get(S);if(S.isRenderTargetTexture===!1&&S.version>0&&U.__version!==S.version){Pe(U,S,p);return}else S.isExternalTexture&&(U.__webglTexture=S.sourceTexture?S.sourceTexture:null);t.bindTexture(i.TEXTURE_2D_ARRAY,U.__webglTexture,i.TEXTURE0+p)}function te(S,p){let U=n.get(S);if(S.isRenderTargetTexture===!1&&S.version>0&&U.__version!==S.version){Pe(U,S,p);return}t.bindTexture(i.TEXTURE_3D,U.__webglTexture,i.TEXTURE0+p)}function de(S,p){let U=n.get(S);if(S.isCubeDepthTexture!==!0&&S.version>0&&U.__version!==S.version){De(U,S,p);return}t.bindTexture(i.TEXTURE_CUBE_MAP,U.__webglTexture,i.TEXTURE0+p)}let me={[or]:i.REPEAT,[cn]:i.CLAMP_TO_EDGE,[lr]:i.MIRRORED_REPEAT},He={[Mt]:i.NEAREST,[il]:i.NEAREST_MIPMAP_NEAREST,[ms]:i.NEAREST_MIPMAP_LINEAR,[bt]:i.LINEAR,[Ur]:i.LINEAR_MIPMAP_NEAREST,[Xn]:i.LINEAR_MIPMAP_LINEAR},nt={[al]:i.NEVER,[ul]:i.ALWAYS,[ol]:i.LESS,[_0]:i.LEQUAL,[ll]:i.EQUAL,[x0]:i.GEQUAL,[cl]:i.GREATER,[hl]:i.NOTEQUAL};function We(S,p){if(p.type===tn&&e.has("OES_texture_float_linear")===!1&&(p.magFilter===bt||p.magFilter===Ur||p.magFilter===ms||p.magFilter===Xn||p.minFilter===bt||p.minFilter===Ur||p.minFilter===ms||p.minFilter===Xn)&&we("WebGLRenderer: Unable to use linear filtering with floating point textures. OES_texture_float_linear not supported on this device."),i.texParameteri(S,i.TEXTURE_WRAP_S,me[p.wrapS]),i.texParameteri(S,i.TEXTURE_WRAP_T,me[p.wrapT]),(S===i.TEXTURE_3D||S===i.TEXTURE_2D_ARRAY)&&i.texParameteri(S,i.TEXTURE_WRAP_R,me[p.wrapR]),i.texParameteri(S,i.TEXTURE_MAG_FILTER,He[p.magFilter]),i.texParameteri(S,i.TEXTURE_MIN_FILTER,He[p.minFilter]),p.compareFunction&&(i.texParameteri(S,i.TEXTURE_COMPARE_MODE,i.COMPARE_REF_TO_TEXTURE),i.texParameteri(S,i.TEXTURE_COMPARE_FUNC,nt[p.compareFunction])),e.has("EXT_texture_filter_anisotropic")===!0){if(p.magFilter===Mt||p.minFilter!==ms&&p.minFilter!==Xn||p.type===tn&&e.has("OES_texture_float_linear")===!1)return;if(p.anisotropy>1||n.get(p).__currentAnisotropy){let U=e.get("EXT_texture_filter_anisotropic");i.texParameterf(S,U.TEXTURE_MAX_ANISOTROPY_EXT,Math.min(p.anisotropy,s.getMaxAnisotropy())),n.get(p).__currentAnisotropy=p.anisotropy}}}function K(S,p){let U=!1;S.__webglInit===void 0&&(S.__webglInit=!0,p.addEventListener("dispose",w));let k=p.source,W=g.get(k);W===void 0&&(W={},g.set(k,W));let ne=H(p);if(ne!==S.__cacheKey){W[ne]===void 0&&(W[ne]={texture:i.createTexture(),usedTimes:0},a.memory.textures++,U=!0),W[ne].usedTimes++;let re=W[S.__cacheKey];re!==void 0&&(W[S.__cacheKey].usedTimes--,re.usedTimes===0&&I(p)),S.__cacheKey=ne,S.__webglTexture=W[ne].texture}return U}function se(S,p,U){return Math.floor(Math.floor(S/U)/p)}function ee(S,p,U,k){let ne=S.updateRanges;if(ne.length===0)t.texSubImage2D(i.TEXTURE_2D,0,0,0,p.width,p.height,U,k,p.data);else{ne.sort((Me,ce)=>Me.start-ce.start);let re=0;for(let Me=1;Me<ne.length;Me++){let ce=ne[re],oe=ne[Me],Te=ce.start+ce.count,Ae=se(oe.start,p.width,4),Ue=se(ce.start,p.width,4);oe.start<=Te+1&&Ae===Ue&&se(oe.start+oe.count-1,p.width,4)===Ae?ce.count=Math.max(ce.count,oe.start+oe.count-ce.start):(++re,ne[re]=oe)}ne.length=re+1;let q=t.getParameter(i.UNPACK_ROW_LENGTH),$=t.getParameter(i.UNPACK_SKIP_PIXELS),ae=t.getParameter(i.UNPACK_SKIP_ROWS);t.pixelStorei(i.UNPACK_ROW_LENGTH,p.width);for(let Me=0,ce=ne.length;Me<ce;Me++){let oe=ne[Me],Te=Math.floor(oe.start/4),Ae=Math.ceil(oe.count/4),Ue=Te%p.width,P=Math.floor(Te/p.width),ie=Ae,J=1;t.pixelStorei(i.UNPACK_SKIP_PIXELS,Ue),t.pixelStorei(i.UNPACK_SKIP_ROWS,P),t.texSubImage2D(i.TEXTURE_2D,0,Ue,P,ie,J,U,k,p.data)}S.clearUpdateRanges(),t.pixelStorei(i.UNPACK_ROW_LENGTH,q),t.pixelStorei(i.UNPACK_SKIP_PIXELS,$),t.pixelStorei(i.UNPACK_SKIP_ROWS,ae)}}function Pe(S,p,U){let k=i.TEXTURE_2D;(p.isDataArrayTexture||p.isCompressedArrayTexture)&&(k=i.TEXTURE_2D_ARRAY),p.isData3DTexture&&(k=i.TEXTURE_3D);let W=K(S,p),ne=p.source;t.bindTexture(k,S.__webglTexture,i.TEXTURE0+U);let re=n.get(ne);if(ne.version!==re.__version||W===!0){if(t.activeTexture(i.TEXTURE0+U),(typeof ImageBitmap<"u"&&p.image instanceof ImageBitmap)===!1){let J=ze.getPrimaries(ze.workingColorSpace),le=p.colorSpace===An?null:ze.getPrimaries(p.colorSpace),pe=p.colorSpace===An||J===le?i.NONE:i.BROWSER_DEFAULT_WEBGL;t.pixelStorei(i.UNPACK_FLIP_Y_WEBGL,p.flipY),t.pixelStorei(i.UNPACK_PREMULTIPLY_ALPHA_WEBGL,p.premultiplyAlpha),t.pixelStorei(i.UNPACK_COLORSPACE_CONVERSION_WEBGL,pe)}t.pixelStorei(i.UNPACK_ALIGNMENT,p.unpackAlignment);let $=m(p.image,!1,s.maxTextureSize);$=Ft(p,$);let ae=r.convert(p.format,p.colorSpace),Me=r.convert(p.type),ce=y(p.internalFormat,ae,Me,p.normalized,p.colorSpace,p.isVideoTexture);We(k,p);let oe,Te=p.mipmaps,Ae=p.isVideoTexture!==!0,Ue=re.__version===void 0||W===!0,P=ne.dataReady,ie=b(p,$);if(p.isDepthTexture)ce=E(p.format===qn,p.type),Ue&&(Ae?t.texStorage2D(i.TEXTURE_2D,1,ce,$.width,$.height):t.texImage2D(i.TEXTURE_2D,0,ce,$.width,$.height,0,ae,Me,null));else if(p.isDataTexture)if(Te.length>0){Ae&&Ue&&t.texStorage2D(i.TEXTURE_2D,ie,ce,Te[0].width,Te[0].height);for(let J=0,le=Te.length;J<le;J++)oe=Te[J],Ae?P&&t.texSubImage2D(i.TEXTURE_2D,J,0,0,oe.width,oe.height,ae,Me,oe.data):t.texImage2D(i.TEXTURE_2D,J,ce,oe.width,oe.height,0,ae,Me,oe.data);p.generateMipmaps=!1}else Ae?(Ue&&t.texStorage2D(i.TEXTURE_2D,ie,ce,$.width,$.height),P&&ee(p,$,ae,Me)):t.texImage2D(i.TEXTURE_2D,0,ce,$.width,$.height,0,ae,Me,$.data);else if(p.isCompressedTexture)if(p.isCompressedArrayTexture){Ae&&Ue&&t.texStorage3D(i.TEXTURE_2D_ARRAY,ie,ce,Te[0].width,Te[0].height,$.depth);for(let J=0,le=Te.length;J<le;J++)if(oe=Te[J],p.format!==Zt)if(ae!==null)if(Ae){if(P)if(p.layerUpdates.size>0){let pe=Na(oe.width,oe.height,p.format,p.type);for(let j of p.layerUpdates){let ye=oe.data.subarray(j*pe/oe.data.BYTES_PER_ELEMENT,(j+1)*pe/oe.data.BYTES_PER_ELEMENT);t.compressedTexSubImage3D(i.TEXTURE_2D_ARRAY,J,0,0,j,oe.width,oe.height,1,ae,ye)}p.clearLayerUpdates()}else t.compressedTexSubImage3D(i.TEXTURE_2D_ARRAY,J,0,0,0,oe.width,oe.height,$.depth,ae,oe.data)}else t.compressedTexImage3D(i.TEXTURE_2D_ARRAY,J,ce,oe.width,oe.height,$.depth,0,oe.data,0,0);else we("WebGLRenderer: Attempt to load unsupported compressed texture format in .uploadTexture()");else Ae?P&&t.texSubImage3D(i.TEXTURE_2D_ARRAY,J,0,0,0,oe.width,oe.height,$.depth,ae,Me,oe.data):t.texImage3D(i.TEXTURE_2D_ARRAY,J,ce,oe.width,oe.height,$.depth,0,ae,Me,oe.data)}else{Ae&&Ue&&t.texStorage2D(i.TEXTURE_2D,ie,ce,Te[0].width,Te[0].height);for(let J=0,le=Te.length;J<le;J++)oe=Te[J],p.format!==Zt?ae!==null?Ae?P&&t.compressedTexSubImage2D(i.TEXTURE_2D,J,0,0,oe.width,oe.height,ae,oe.data):t.compressedTexImage2D(i.TEXTURE_2D,J,ce,oe.width,oe.height,0,oe.data):we("WebGLRenderer: Attempt to load unsupported compressed texture format in .uploadTexture()"):Ae?P&&t.texSubImage2D(i.TEXTURE_2D,J,0,0,oe.width,oe.height,ae,Me,oe.data):t.texImage2D(i.TEXTURE_2D,J,ce,oe.width,oe.height,0,ae,Me,oe.data)}else if(p.isDataArrayTexture)if(Ae){if(Ue&&t.texStorage3D(i.TEXTURE_2D_ARRAY,ie,ce,$.width,$.height,$.depth),P)if(p.layerUpdates.size>0){let J=Na($.width,$.height,p.format,p.type);for(let le of p.layerUpdates){let pe=$.data.subarray(le*J/$.data.BYTES_PER_ELEMENT,(le+1)*J/$.data.BYTES_PER_ELEMENT);t.texSubImage3D(i.TEXTURE_2D_ARRAY,0,0,0,le,$.width,$.height,1,ae,Me,pe)}p.clearLayerUpdates()}else t.texSubImage3D(i.TEXTURE_2D_ARRAY,0,0,0,0,$.width,$.height,$.depth,ae,Me,$.data)}else t.texImage3D(i.TEXTURE_2D_ARRAY,0,ce,$.width,$.height,$.depth,0,ae,Me,$.data);else if(p.isData3DTexture)Ae?(Ue&&t.texStorage3D(i.TEXTURE_3D,ie,ce,$.width,$.height,$.depth),P&&t.texSubImage3D(i.TEXTURE_3D,0,0,0,0,$.width,$.height,$.depth,ae,Me,$.data)):t.texImage3D(i.TEXTURE_3D,0,ce,$.width,$.height,$.depth,0,ae,Me,$.data);else if(p.isFramebufferTexture){if(Ue)if(Ae)t.texStorage2D(i.TEXTURE_2D,ie,ce,$.width,$.height);else{let J=$.width,le=$.height;for(let pe=0;pe<ie;pe++)t.texImage2D(i.TEXTURE_2D,pe,ce,J,le,0,ae,Me,null),J>>=1,le>>=1}}else if(p.isHTMLTexture){if("texElementImage2D"in i){let J=i.canvas;if(J.hasAttribute("layoutsubtree")||J.setAttribute("layoutsubtree","true"),$.parentNode!==J){J.appendChild($),f.add(p),J.onpaint=le=>{let pe=le.changedElements;for(let j of f)pe.includes(j.image)&&(j.needsUpdate=!0)},J.requestPaint();return}if(i.texElementImage2D.length===3)i.texElementImage2D(i.TEXTURE_2D,i.RGBA8,$);else{let pe=i.RGBA,j=i.RGBA,ye=i.UNSIGNED_BYTE;i.texElementImage2D(i.TEXTURE_2D,0,pe,j,ye,$)}i.texParameteri(i.TEXTURE_2D,i.TEXTURE_MIN_FILTER,i.LINEAR),i.texParameteri(i.TEXTURE_2D,i.TEXTURE_WRAP_S,i.CLAMP_TO_EDGE),i.texParameteri(i.TEXTURE_2D,i.TEXTURE_WRAP_T,i.CLAMP_TO_EDGE)}}else if(Te.length>0){if(Ae&&Ue){let J=Ye(Te[0]);t.texStorage2D(i.TEXTURE_2D,ie,ce,J.width,J.height)}for(let J=0,le=Te.length;J<le;J++)oe=Te[J],Ae?P&&t.texSubImage2D(i.TEXTURE_2D,J,0,0,ae,Me,oe):t.texImage2D(i.TEXTURE_2D,J,ce,ae,Me,oe);p.generateMipmaps=!1}else if(Ae){if(Ue){let J=Ye($);t.texStorage2D(i.TEXTURE_2D,ie,ce,J.width,J.height)}P&&t.texSubImage2D(i.TEXTURE_2D,0,0,0,ae,Me,$)}else t.texImage2D(i.TEXTURE_2D,0,ce,ae,Me,$);d(p)&&A(k),re.__version=ne.version,p.onUpdate&&p.onUpdate(p)}S.__version=p.version}function De(S,p,U){if(p.image.length!==6)return;let k=K(S,p),W=p.source;t.bindTexture(i.TEXTURE_CUBE_MAP,S.__webglTexture,i.TEXTURE0+U);let ne=n.get(W);if(W.version!==ne.__version||k===!0){t.activeTexture(i.TEXTURE0+U);let re=ze.getPrimaries(ze.workingColorSpace),q=p.colorSpace===An?null:ze.getPrimaries(p.colorSpace),$=p.colorSpace===An||re===q?i.NONE:i.BROWSER_DEFAULT_WEBGL;t.pixelStorei(i.UNPACK_FLIP_Y_WEBGL,p.flipY),t.pixelStorei(i.UNPACK_PREMULTIPLY_ALPHA_WEBGL,p.premultiplyAlpha),t.pixelStorei(i.UNPACK_ALIGNMENT,p.unpackAlignment),t.pixelStorei(i.UNPACK_COLORSPACE_CONVERSION_WEBGL,$);let ae=p.isCompressedTexture||p.image[0].isCompressedTexture,Me=p.image[0]&&p.image[0].isDataTexture,ce=[];for(let j=0;j<6;j++)!ae&&!Me?ce[j]=m(p.image[j],!0,s.maxCubemapSize):ce[j]=Me?p.image[j].image:p.image[j],ce[j]=Ft(p,ce[j]);let oe=ce[0],Te=r.convert(p.format,p.colorSpace),Ae=r.convert(p.type),Ue=y(p.internalFormat,Te,Ae,p.normalized,p.colorSpace),P=p.isVideoTexture!==!0,ie=ne.__version===void 0||k===!0,J=W.dataReady,le=b(p,oe);We(i.TEXTURE_CUBE_MAP,p);let pe;if(ae){P&&ie&&t.texStorage2D(i.TEXTURE_CUBE_MAP,le,Ue,oe.width,oe.height);for(let j=0;j<6;j++){pe=ce[j].mipmaps;for(let ye=0;ye<pe.length;ye++){let xe=pe[ye];p.format!==Zt?Te!==null?P?J&&t.compressedTexSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye,0,0,xe.width,xe.height,Te,xe.data):t.compressedTexImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye,Ue,xe.width,xe.height,0,xe.data):we("WebGLRenderer: Attempt to load unsupported compressed texture format in .setTextureCube()"):P?J&&t.texSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye,0,0,xe.width,xe.height,Te,Ae,xe.data):t.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye,Ue,xe.width,xe.height,0,Te,Ae,xe.data)}}}else{if(pe=p.mipmaps,P&&ie){pe.length>0&&le++;let j=Ye(ce[0]);t.texStorage2D(i.TEXTURE_CUBE_MAP,le,Ue,j.width,j.height)}for(let j=0;j<6;j++)if(Me){P?J&&t.texSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,0,0,0,ce[j].width,ce[j].height,Te,Ae,ce[j].data):t.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,0,Ue,ce[j].width,ce[j].height,0,Te,Ae,ce[j].data);for(let ye=0;ye<pe.length;ye++){let st=pe[ye].image[j].image;P?J&&t.texSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye+1,0,0,st.width,st.height,Te,Ae,st.data):t.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye+1,Ue,st.width,st.height,0,Te,Ae,st.data)}}else{P?J&&t.texSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,0,0,0,Te,Ae,ce[j]):t.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,0,Ue,Te,Ae,ce[j]);for(let ye=0;ye<pe.length;ye++){let xe=pe[ye];P?J&&t.texSubImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye+1,0,0,Te,Ae,xe.image[j]):t.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+j,ye+1,Ue,Te,Ae,xe.image[j])}}}d(p)&&A(i.TEXTURE_CUBE_MAP),ne.__version=W.version,p.onUpdate&&p.onUpdate(p)}S.__version=p.version}function Ee(S,p,U,k,W,ne){let re=r.convert(U.format,U.colorSpace),q=r.convert(U.type),$=y(U.internalFormat,re,q,U.normalized,U.colorSpace),ae=n.get(p),Me=n.get(U);if(Me.__renderTarget=p,!ae.__hasExternalTextures){let ce=Math.max(1,p.width>>ne),oe=Math.max(1,p.height>>ne);W===i.TEXTURE_3D||W===i.TEXTURE_2D_ARRAY?t.texImage3D(W,ne,$,ce,oe,p.depth,0,re,q,null):t.texImage2D(W,ne,$,ce,oe,0,re,q,null)}t.bindFramebuffer(i.FRAMEBUFFER,S),ft(p)?o.framebufferTexture2DMultisampleEXT(i.FRAMEBUFFER,k,W,Me.__webglTexture,0,it(p)):(W===i.TEXTURE_2D||W>=i.TEXTURE_CUBE_MAP_POSITIVE_X&&W<=i.TEXTURE_CUBE_MAP_NEGATIVE_Z)&&i.framebufferTexture2D(i.FRAMEBUFFER,k,W,Me.__webglTexture,ne),t.bindFramebuffer(i.FRAMEBUFFER,null)}function ot(S,p,U){if(i.bindRenderbuffer(i.RENDERBUFFER,S),p.depthBuffer){let k=p.depthTexture,W=k&&k.isDepthTexture?k.type:null,ne=E(p.stencilBuffer,W),re=p.stencilBuffer?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT;ft(p)?o.renderbufferStorageMultisampleEXT(i.RENDERBUFFER,it(p),ne,p.width,p.height):U?i.renderbufferStorageMultisample(i.RENDERBUFFER,it(p),ne,p.width,p.height):i.renderbufferStorage(i.RENDERBUFFER,ne,p.width,p.height),i.framebufferRenderbuffer(i.FRAMEBUFFER,re,i.RENDERBUFFER,S)}else{let k=p.textures;for(let W=0;W<k.length;W++){let ne=k[W],re=r.convert(ne.format,ne.colorSpace),q=r.convert(ne.type),$=y(ne.internalFormat,re,q,ne.normalized,ne.colorSpace);ft(p)?o.renderbufferStorageMultisampleEXT(i.RENDERBUFFER,it(p),$,p.width,p.height):U?i.renderbufferStorageMultisample(i.RENDERBUFFER,it(p),$,p.width,p.height):i.renderbufferStorage(i.RENDERBUFFER,$,p.width,p.height)}}i.bindRenderbuffer(i.RENDERBUFFER,null)}function Be(S,p,U){let k=p.isWebGLCubeRenderTarget===!0;if(t.bindFramebuffer(i.FRAMEBUFFER,S),!(p.depthTexture&&p.depthTexture.isDepthTexture))throw new Error("THREE.WebGLTextures: renderTarget.depthTexture must be an instance of THREE.DepthTexture.");let W=n.get(p.depthTexture);if(W.__renderTarget=p,(!W.__webglTexture||p.depthTexture.image.width!==p.width||p.depthTexture.image.height!==p.height)&&(p.depthTexture.image.width=p.width,p.depthTexture.image.height=p.height,p.depthTexture.needsUpdate=!0),k){if(W.__webglInit===void 0&&(W.__webglInit=!0,p.depthTexture.addEventListener("dispose",w)),W.__webglTexture===void 0){W.__webglTexture=i.createTexture(),t.bindTexture(i.TEXTURE_CUBE_MAP,W.__webglTexture),We(i.TEXTURE_CUBE_MAP,p.depthTexture);let ae=r.convert(p.depthTexture.format),Me=r.convert(p.depthTexture.type),ce;p.depthTexture.format===un?ce=i.DEPTH_COMPONENT24:p.depthTexture.format===qn&&(ce=i.DEPTH24_STENCIL8);for(let oe=0;oe<6;oe++)i.texImage2D(i.TEXTURE_CUBE_MAP_POSITIVE_X+oe,0,ce,p.width,p.height,0,ae,Me,null)}}else O(p.depthTexture,0);let ne=W.__webglTexture,re=it(p),q=k?i.TEXTURE_CUBE_MAP_POSITIVE_X+U:i.TEXTURE_2D,$=p.depthTexture.format===qn?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT;if(p.depthTexture.format===un)ft(p)?o.framebufferTexture2DMultisampleEXT(i.FRAMEBUFFER,$,q,ne,0,re):i.framebufferTexture2D(i.FRAMEBUFFER,$,q,ne,0);else if(p.depthTexture.format===qn)ft(p)?o.framebufferTexture2DMultisampleEXT(i.FRAMEBUFFER,$,q,ne,0,re):i.framebufferTexture2D(i.FRAMEBUFFER,$,q,ne,0);else throw new Error("THREE.WebGLTextures: Unknown depthTexture format.")}function Je(S){let p=n.get(S),U=S.isWebGLCubeRenderTarget===!0;if(p.__boundDepthTexture!==S.depthTexture){let k=S.depthTexture;if(p.__depthDisposeCallback&&p.__depthDisposeCallback(),k){let W=()=>{delete p.__boundDepthTexture,delete p.__depthDisposeCallback,k.removeEventListener("dispose",W)};k.addEventListener("dispose",W),p.__depthDisposeCallback=W}p.__boundDepthTexture=k}if(S.depthTexture&&!p.__autoAllocateDepthBuffer)if(U)for(let k=0;k<6;k++)Be(p.__webglFramebuffer[k],S,k);else{let k=S.texture.mipmaps;k&&k.length>0?Be(p.__webglFramebuffer[0],S,0):Be(p.__webglFramebuffer,S,0)}else if(U){p.__webglDepthbuffer=[];for(let k=0;k<6;k++)if(t.bindFramebuffer(i.FRAMEBUFFER,p.__webglFramebuffer[k]),p.__webglDepthbuffer[k]===void 0)p.__webglDepthbuffer[k]=i.createRenderbuffer(),ot(p.__webglDepthbuffer[k],S,!1);else{let W=S.stencilBuffer?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT,ne=p.__webglDepthbuffer[k];i.bindRenderbuffer(i.RENDERBUFFER,ne),i.framebufferRenderbuffer(i.FRAMEBUFFER,W,i.RENDERBUFFER,ne)}}else{let k=S.texture.mipmaps;if(k&&k.length>0?t.bindFramebuffer(i.FRAMEBUFFER,p.__webglFramebuffer[0]):t.bindFramebuffer(i.FRAMEBUFFER,p.__webglFramebuffer),p.__webglDepthbuffer===void 0)p.__webglDepthbuffer=i.createRenderbuffer(),ot(p.__webglDepthbuffer,S,!1);else{let W=S.stencilBuffer?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT,ne=p.__webglDepthbuffer;i.bindRenderbuffer(i.RENDERBUFFER,ne),i.framebufferRenderbuffer(i.FRAMEBUFFER,W,i.RENDERBUFFER,ne)}}t.bindFramebuffer(i.FRAMEBUFFER,null)}function Xe(S,p,U){let k=n.get(S);p!==void 0&&Ee(k.__webglFramebuffer,S,S.texture,i.COLOR_ATTACHMENT0,i.TEXTURE_2D,0),U!==void 0&&Je(S)}function ke(S){let p=S.texture,U=n.get(S),k=n.get(p);S.addEventListener("dispose",x);let W=S.textures,ne=S.isWebGLCubeRenderTarget===!0,re=W.length>1;if(re||(k.__webglTexture===void 0&&(k.__webglTexture=i.createTexture()),k.__version=p.version,a.memory.textures++),ne){U.__webglFramebuffer=[];for(let q=0;q<6;q++)if(p.mipmaps&&p.mipmaps.length>0){U.__webglFramebuffer[q]=[];for(let $=0;$<p.mipmaps.length;$++)U.__webglFramebuffer[q][$]=i.createFramebuffer()}else U.__webglFramebuffer[q]=i.createFramebuffer()}else{if(p.mipmaps&&p.mipmaps.length>0){U.__webglFramebuffer=[];for(let q=0;q<p.mipmaps.length;q++)U.__webglFramebuffer[q]=i.createFramebuffer()}else U.__webglFramebuffer=i.createFramebuffer();if(re)for(let q=0,$=W.length;q<$;q++){let ae=n.get(W[q]);ae.__webglTexture===void 0&&(ae.__webglTexture=i.createTexture(),a.memory.textures++)}if(S.samples>0&&ft(S)===!1){U.__webglMultisampledFramebuffer=i.createFramebuffer(),U.__webglColorRenderbuffer=[],t.bindFramebuffer(i.FRAMEBUFFER,U.__webglMultisampledFramebuffer);for(let q=0;q<W.length;q++){let $=W[q];U.__webglColorRenderbuffer[q]=i.createRenderbuffer(),i.bindRenderbuffer(i.RENDERBUFFER,U.__webglColorRenderbuffer[q]);let ae=r.convert($.format,$.colorSpace),Me=r.convert($.type),ce=y($.internalFormat,ae,Me,$.normalized,$.colorSpace,S.isXRRenderTarget===!0),oe=it(S);i.renderbufferStorageMultisample(i.RENDERBUFFER,oe,ce,S.width,S.height),i.framebufferRenderbuffer(i.FRAMEBUFFER,i.COLOR_ATTACHMENT0+q,i.RENDERBUFFER,U.__webglColorRenderbuffer[q])}i.bindRenderbuffer(i.RENDERBUFFER,null),S.depthBuffer&&(U.__webglDepthRenderbuffer=i.createRenderbuffer(),ot(U.__webglDepthRenderbuffer,S,!0)),t.bindFramebuffer(i.FRAMEBUFFER,null)}}if(ne){t.bindTexture(i.TEXTURE_CUBE_MAP,k.__webglTexture),We(i.TEXTURE_CUBE_MAP,p);for(let q=0;q<6;q++)if(p.mipmaps&&p.mipmaps.length>0)for(let $=0;$<p.mipmaps.length;$++)Ee(U.__webglFramebuffer[q][$],S,p,i.COLOR_ATTACHMENT0,i.TEXTURE_CUBE_MAP_POSITIVE_X+q,$);else Ee(U.__webglFramebuffer[q],S,p,i.COLOR_ATTACHMENT0,i.TEXTURE_CUBE_MAP_POSITIVE_X+q,0);d(p)&&A(i.TEXTURE_CUBE_MAP),t.unbindTexture()}else if(re){for(let q=0,$=W.length;q<$;q++){let ae=W[q],Me=n.get(ae),ce=i.TEXTURE_2D;(S.isWebGL3DRenderTarget||S.isWebGLArrayRenderTarget)&&(ce=S.isWebGL3DRenderTarget?i.TEXTURE_3D:i.TEXTURE_2D_ARRAY),t.bindTexture(ce,Me.__webglTexture),We(ce,ae),Ee(U.__webglFramebuffer,S,ae,i.COLOR_ATTACHMENT0+q,ce,0),d(ae)&&A(ce)}t.unbindTexture()}else{let q=i.TEXTURE_2D;if((S.isWebGL3DRenderTarget||S.isWebGLArrayRenderTarget)&&(q=S.isWebGL3DRenderTarget?i.TEXTURE_3D:i.TEXTURE_2D_ARRAY),t.bindTexture(q,k.__webglTexture),We(q,p),p.mipmaps&&p.mipmaps.length>0)for(let $=0;$<p.mipmaps.length;$++)Ee(U.__webglFramebuffer[$],S,p,i.COLOR_ATTACHMENT0,q,$);else Ee(U.__webglFramebuffer,S,p,i.COLOR_ATTACHMENT0,q,0);d(p)&&A(q),t.unbindTexture()}S.depthBuffer&&Je(S)}function dt(S){let p=S.textures;for(let U=0,k=p.length;U<k;U++){let W=p[U];if(d(W)){let ne=C(S),re=n.get(W).__webglTexture;t.bindTexture(ne,re),A(ne),t.unbindTexture()}}}let mt=[],vt=[];function St(S){if(S.samples>0){if(ft(S)===!1){let p=S.textures,U=S.width,k=S.height,W=i.COLOR_BUFFER_BIT,ne=S.stencilBuffer?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT,re=n.get(S),q=p.length>1;if(q)for(let ae=0;ae<p.length;ae++)t.bindFramebuffer(i.FRAMEBUFFER,re.__webglMultisampledFramebuffer),i.framebufferRenderbuffer(i.FRAMEBUFFER,i.COLOR_ATTACHMENT0+ae,i.RENDERBUFFER,null),t.bindFramebuffer(i.FRAMEBUFFER,re.__webglFramebuffer),i.framebufferTexture2D(i.DRAW_FRAMEBUFFER,i.COLOR_ATTACHMENT0+ae,i.TEXTURE_2D,null,0);t.bindFramebuffer(i.READ_FRAMEBUFFER,re.__webglMultisampledFramebuffer);let $=S.texture.mipmaps;$&&$.length>0?t.bindFramebuffer(i.DRAW_FRAMEBUFFER,re.__webglFramebuffer[0]):t.bindFramebuffer(i.DRAW_FRAMEBUFFER,re.__webglFramebuffer);for(let ae=0;ae<p.length;ae++){if(S.resolveDepthBuffer&&(S.depthBuffer&&(W|=i.DEPTH_BUFFER_BIT),S.stencilBuffer&&S.resolveStencilBuffer&&(W|=i.STENCIL_BUFFER_BIT)),q){i.framebufferRenderbuffer(i.READ_FRAMEBUFFER,i.COLOR_ATTACHMENT0,i.RENDERBUFFER,re.__webglColorRenderbuffer[ae]);let Me=n.get(p[ae]).__webglTexture;i.framebufferTexture2D(i.DRAW_FRAMEBUFFER,i.COLOR_ATTACHMENT0,i.TEXTURE_2D,Me,0)}i.blitFramebuffer(0,0,U,k,0,0,U,k,W,i.NEAREST),c===!0&&(mt.length=0,vt.length=0,mt.push(i.COLOR_ATTACHMENT0+ae),S.depthBuffer&&S.resolveDepthBuffer===!1&&(mt.push(ne),vt.push(ne),i.invalidateFramebuffer(i.DRAW_FRAMEBUFFER,vt)),i.invalidateFramebuffer(i.READ_FRAMEBUFFER,mt))}if(t.bindFramebuffer(i.READ_FRAMEBUFFER,null),t.bindFramebuffer(i.DRAW_FRAMEBUFFER,null),q)for(let ae=0;ae<p.length;ae++){t.bindFramebuffer(i.FRAMEBUFFER,re.__webglMultisampledFramebuffer),i.framebufferRenderbuffer(i.FRAMEBUFFER,i.COLOR_ATTACHMENT0+ae,i.RENDERBUFFER,re.__webglColorRenderbuffer[ae]);let Me=n.get(p[ae]).__webglTexture;t.bindFramebuffer(i.FRAMEBUFFER,re.__webglFramebuffer),i.framebufferTexture2D(i.DRAW_FRAMEBUFFER,i.COLOR_ATTACHMENT0+ae,i.TEXTURE_2D,Me,0)}t.bindFramebuffer(i.DRAW_FRAMEBUFFER,re.__webglMultisampledFramebuffer)}else if(S.depthBuffer&&S.resolveDepthBuffer===!1&&c){let p=S.stencilBuffer?i.DEPTH_STENCIL_ATTACHMENT:i.DEPTH_ATTACHMENT;i.invalidateFramebuffer(i.DRAW_FRAMEBUFFER,[p])}}}function it(S){return Math.min(s.maxSamples,S.samples)}function ft(S){let p=n.get(S);return S.samples>0&&e.has("WEBGL_multisampled_render_to_texture")===!0&&p.__useRenderToTexture!==!1}function L(S){let p=a.render.frame;u.get(S)!==p&&(u.set(S,p),S.update())}function Ft(S,p){let U=S.colorSpace,k=S.format,W=S.type;return S.isCompressedTexture===!0||S.isVideoTexture===!0||U!==Xi&&U!==An&&(ze.getTransfer(U)===qe?(k!==Zt||W!==Ht)&&we("WebGLTextures: sRGB encoded textures have to use RGBAFormat and UnsignedByteType."):Ce("WebGLTextures: Unsupported texture color space:",U)),p}function Ye(S){return typeof HTMLImageElement<"u"&&S instanceof HTMLImageElement?(l.width=S.naturalWidth||S.width,l.height=S.naturalHeight||S.height):typeof VideoFrame<"u"&&S instanceof VideoFrame?(l.width=S.displayWidth,l.height=S.displayHeight):(l.width=S.width,l.height=S.height),l}this.allocateTextureUnit=X,this.resetTextureUnits=Y,this.getTextureUnits=Z,this.setTextureUnits=z,this.setTexture2D=O,this.setTexture2DArray=Q,this.setTexture3D=te,this.setTextureCube=de,this.rebindTextures=Xe,this.setupRenderTarget=ke,this.updateRenderTargetMipmap=dt,this.updateMultisampleRenderTarget=St,this.setupDepthRenderbuffer=Je,this.setupFrameBufferTexture=Ee,this.useMultisampledRTT=ft,this.isReversedDepthBuffer=function(){return t.buffers.depth.getReversed()}}function gp(i,e){function t(n,s=An){let r,a=ze.getTransfer(s);if(n===Ht)return i.UNSIGNED_BYTE;if(n===Fr)return i.UNSIGNED_SHORT_4_4_4_4;if(n===Or)return i.UNSIGNED_SHORT_5_5_5_1;if(n===Ta)return i.UNSIGNED_INT_5_9_9_9_REV;if(n===Ea)return i.UNSIGNED_INT_10F_11F_11F_REV;if(n===Sa)return i.BYTE;if(n===ba)return i.SHORT;if(n===Ii)return i.UNSIGNED_SHORT;if(n===Nr)return i.INT;if(n===en)return i.UNSIGNED_INT;if(n===tn)return i.FLOAT;if(n===It)return i.HALF_FLOAT;if(n===Aa)return i.ALPHA;if(n===wa)return i.RGB;if(n===Zt)return i.RGBA;if(n===un)return i.DEPTH_COMPONENT;if(n===qn)return i.DEPTH_STENCIL;if(n===Ca)return i.RED;if(n===Br)return i.RED_INTEGER;if(n===Yn)return i.RG;if(n===zr)return i.RG_INTEGER;if(n===Vr)return i.RGBA_INTEGER;if(n===gs||n===_s||n===xs||n===vs)if(a===qe)if(r=e.get("WEBGL_compressed_texture_s3tc_srgb"),r!==null){if(n===gs)return r.COMPRESSED_SRGB_S3TC_DXT1_EXT;if(n===_s)return r.COMPRESSED_SRGB_ALPHA_S3TC_DXT1_EXT;if(n===xs)return r.COMPRESSED_SRGB_ALPHA_S3TC_DXT3_EXT;if(n===vs)return r.COMPRESSED_SRGB_ALPHA_S3TC_DXT5_EXT}else return null;else if(r=e.get("WEBGL_compressed_texture_s3tc"),r!==null){if(n===gs)return r.COMPRESSED_RGB_S3TC_DXT1_EXT;if(n===_s)return r.COMPRESSED_RGBA_S3TC_DXT1_EXT;if(n===xs)return r.COMPRESSED_RGBA_S3TC_DXT3_EXT;if(n===vs)return r.COMPRESSED_RGBA_S3TC_DXT5_EXT}else return null;if(n===kr||n===Gr||n===Hr||n===Wr)if(r=e.get("WEBGL_compressed_texture_pvrtc"),r!==null){if(n===kr)return r.COMPRESSED_RGB_PVRTC_4BPPV1_IMG;if(n===Gr)return r.COMPRESSED_RGB_PVRTC_2BPPV1_IMG;if(n===Hr)return r.COMPRESSED_RGBA_PVRTC_4BPPV1_IMG;if(n===Wr)return r.COMPRESSED_RGBA_PVRTC_2BPPV1_IMG}else return null;if(n===Xr||n===qr||n===Yr||n===Zr||n===Jr||n===ys||n===$r)if(r=e.get("WEBGL_compressed_texture_etc"),r!==null){if(n===Xr||n===qr)return a===qe?r.COMPRESSED_SRGB8_ETC2:r.COMPRESSED_RGB8_ETC2;if(n===Yr)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ETC2_EAC:r.COMPRESSED_RGBA8_ETC2_EAC;if(n===Zr)return r.COMPRESSED_R11_EAC;if(n===Jr)return r.COMPRESSED_SIGNED_R11_EAC;if(n===ys)return r.COMPRESSED_RG11_EAC;if(n===$r)return r.COMPRESSED_SIGNED_RG11_EAC}else return null;if(n===Kr||n===Qr||n===jr||n===e0||n===t0||n===n0||n===i0||n===s0||n===r0||n===a0||n===o0||n===l0||n===c0||n===h0)if(r=e.get("WEBGL_compressed_texture_astc"),r!==null){if(n===Kr)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_4x4_KHR:r.COMPRESSED_RGBA_ASTC_4x4_KHR;if(n===Qr)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_5x4_KHR:r.COMPRESSED_RGBA_ASTC_5x4_KHR;if(n===jr)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_5x5_KHR:r.COMPRESSED_RGBA_ASTC_5x5_KHR;if(n===e0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_6x5_KHR:r.COMPRESSED_RGBA_ASTC_6x5_KHR;if(n===t0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_6x6_KHR:r.COMPRESSED_RGBA_ASTC_6x6_KHR;if(n===n0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_8x5_KHR:r.COMPRESSED_RGBA_ASTC_8x5_KHR;if(n===i0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_8x6_KHR:r.COMPRESSED_RGBA_ASTC_8x6_KHR;if(n===s0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_8x8_KHR:r.COMPRESSED_RGBA_ASTC_8x8_KHR;if(n===r0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_10x5_KHR:r.COMPRESSED_RGBA_ASTC_10x5_KHR;if(n===a0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_10x6_KHR:r.COMPRESSED_RGBA_ASTC_10x6_KHR;if(n===o0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_10x8_KHR:r.COMPRESSED_RGBA_ASTC_10x8_KHR;if(n===l0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_10x10_KHR:r.COMPRESSED_RGBA_ASTC_10x10_KHR;if(n===c0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_12x10_KHR:r.COMPRESSED_RGBA_ASTC_12x10_KHR;if(n===h0)return a===qe?r.COMPRESSED_SRGB8_ALPHA8_ASTC_12x12_KHR:r.COMPRESSED_RGBA_ASTC_12x12_KHR}else return null;if(n===u0||n===d0||n===f0)if(r=e.get("EXT_texture_compression_bptc"),r!==null){if(n===u0)return a===qe?r.COMPRESSED_SRGB_ALPHA_BPTC_UNORM_EXT:r.COMPRESSED_RGBA_BPTC_UNORM_EXT;if(n===d0)return r.COMPRESSED_RGB_BPTC_SIGNED_FLOAT_EXT;if(n===f0)return r.COMPRESSED_RGB_BPTC_UNSIGNED_FLOAT_EXT}else return null;if(n===p0||n===m0||n===Ms||n===g0)if(r=e.get("EXT_texture_compression_rgtc"),r!==null){if(n===p0)return r.COMPRESSED_RED_RGTC1_EXT;if(n===m0)return r.COMPRESSED_SIGNED_RED_RGTC1_EXT;if(n===Ms)return r.COMPRESSED_RED_GREEN_RGTC2_EXT;if(n===g0)return r.COMPRESSED_SIGNED_RED_GREEN_RGTC2_EXT}else return null;return n===Li?i.UNSIGNED_INT_24_8:i[n]!==void 0?i[n]:null}return{convert:t}}var _p=`
void main() {

	gl_Position = vec4( position, 1.0 );

}`,xp=`
uniform sampler2DArray depthColor;
uniform float depthWidth;
uniform float depthHeight;

void main() {

	vec2 coord = vec2( gl_FragCoord.x / depthWidth, gl_FragCoord.y / depthHeight );

	if ( coord.x >= 1.0 ) {

		gl_FragDepth = texture( depthColor, vec3( coord.x - 1.0, coord.y, 1 ) ).r;

	} else {

		gl_FragDepth = texture( depthColor, vec3( coord.x, coord.y, 0 ) ).r;

	}

}`,eo=class{constructor(){this.texture=null,this.mesh=null,this.depthNear=0,this.depthFar=0}init(e,t){if(this.texture===null){let n=new rs(e.texture);(e.depthNear!==t.depthNear||e.depthFar!==t.depthFar)&&(this.depthNear=e.depthNear,this.depthFar=e.depthFar),this.texture=n}}getMesh(e){if(this.texture!==null&&this.mesh===null){let t=e.cameras[0].viewport,n=new ut({vertexShader:_p,fragmentShader:xp,uniforms:{depthColor:{value:this.texture},depthWidth:{value:t.z},depthHeight:{value:t.w}}});this.mesh=new Et(new as(20,20),n)}return this.mesh}reset(){this.texture=null,this.mesh=null}getDepthTexture(){return this.texture}},to=class extends dn{constructor(e,t){super();let n=this,s=null,r=1,a=null,o="local-floor",c=1,l=null,u=null,f=null,h=null,g=null,_=null,M=typeof XRWebGLBinding<"u",m=new eo,d={},A=t.getContextAttributes(),C=null,y=null,E=[],b=[],w=new Re,x=null,T=new Rt;T.viewport=new tt;let I=new Rt;I.viewport=new tt;let R=[T,I],F=new Pr,Y=null,Z=null;this.cameraAutoUpdate=!0,this.enabled=!1,this.isPresenting=!1,this.getController=function(K){let se=E[K];return se===void 0&&(se=new wi,E[K]=se),se.getTargetRaySpace()},this.getControllerGrip=function(K){let se=E[K];return se===void 0&&(se=new wi,E[K]=se),se.getGripSpace()},this.getHand=function(K){let se=E[K];return se===void 0&&(se=new wi,E[K]=se),se.getHandSpace()};function z(K){let se=b.indexOf(K.inputSource);if(se===-1)return;let ee=E[se];ee!==void 0&&(ee.update(K.inputSource,K.frame,l||a),ee.dispatchEvent({type:K.type,data:K.inputSource}))}function X(){s.removeEventListener("select",z),s.removeEventListener("selectstart",z),s.removeEventListener("selectend",z),s.removeEventListener("squeeze",z),s.removeEventListener("squeezestart",z),s.removeEventListener("squeezeend",z),s.removeEventListener("end",X),s.removeEventListener("inputsourceschange",H);for(let K=0;K<E.length;K++){let se=b[K];se!==null&&(b[K]=null,E[K].disconnect(se))}Y=null,Z=null,m.reset();for(let K in d)delete d[K];e.setRenderTarget(C),g=null,h=null,f=null,s=null,y=null,We.stop(),n.isPresenting=!1,e.setPixelRatio(x),e.setSize(w.width,w.height,!1),n.dispatchEvent({type:"sessionend"})}this.setFramebufferScaleFactor=function(K){r=K,n.isPresenting===!0&&we("WebXRManager: Cannot change framebuffer scale while presenting.")},this.setReferenceSpaceType=function(K){o=K,n.isPresenting===!0&&we("WebXRManager: Cannot change reference space type while presenting.")},this.getReferenceSpace=function(){return l||a},this.setReferenceSpace=function(K){l=K},this.getBaseLayer=function(){return h!==null?h:g},this.getBinding=function(){return f===null&&M&&(f=new XRWebGLBinding(s,t)),f},this.getFrame=function(){return _},this.getSession=function(){return s},this.setSession=async function(K){if(s=K,s!==null){if(C=e.getRenderTarget(),s.addEventListener("select",z),s.addEventListener("selectstart",z),s.addEventListener("selectend",z),s.addEventListener("squeeze",z),s.addEventListener("squeezestart",z),s.addEventListener("squeezeend",z),s.addEventListener("end",X),s.addEventListener("inputsourceschange",H),A.xrCompatible!==!0&&await t.makeXRCompatible(),x=e.getPixelRatio(),e.getSize(w),M&&"createProjectionLayer"in XRWebGLBinding.prototype){let ee=null,Pe=null,De=null;A.depth&&(De=A.stencil?t.DEPTH24_STENCIL8:t.DEPTH_COMPONENT24,ee=A.stencil?qn:un,Pe=A.stencil?Li:en);let Ee={colorFormat:t.RGBA8,depthFormat:De,scaleFactor:r};f=this.getBinding(),h=f.createProjectionLayer(Ee),s.updateRenderState({layers:[h]}),e.setPixelRatio(1),e.setSize(h.textureWidth,h.textureHeight,!1),y=new gt(h.textureWidth,h.textureHeight,{format:Zt,type:Ht,depthTexture:new En(h.textureWidth,h.textureHeight,Pe,void 0,void 0,void 0,void 0,void 0,void 0,ee),stencilBuffer:A.stencil,colorSpace:e.outputColorSpace,samples:A.antialias?4:0,resolveDepthBuffer:h.ignoreDepthValues===!1,resolveStencilBuffer:h.ignoreDepthValues===!1})}else{let ee={antialias:A.antialias,alpha:!0,depth:A.depth,stencil:A.stencil,framebufferScaleFactor:r};g=new XRWebGLLayer(s,t,ee),s.updateRenderState({baseLayer:g}),e.setPixelRatio(1),e.setSize(g.framebufferWidth,g.framebufferHeight,!1),y=new gt(g.framebufferWidth,g.framebufferHeight,{format:Zt,type:Ht,colorSpace:e.outputColorSpace,stencilBuffer:A.stencil,resolveDepthBuffer:g.ignoreDepthValues===!1,resolveStencilBuffer:g.ignoreDepthValues===!1})}y.isXRRenderTarget=!0,this.setFoveation(c),l=null,a=await s.requestReferenceSpace(o),We.setContext(s),We.start(),n.isPresenting=!0,n.dispatchEvent({type:"sessionstart"})}},this.getEnvironmentBlendMode=function(){if(s!==null)return s.environmentBlendMode},this.getDepthTexture=function(){return m.getDepthTexture()};function H(K){for(let se=0;se<K.removed.length;se++){let ee=K.removed[se],Pe=b.indexOf(ee);Pe>=0&&(b[Pe]=null,E[Pe].disconnect(ee))}for(let se=0;se<K.added.length;se++){let ee=K.added[se],Pe=b.indexOf(ee);if(Pe===-1){for(let Ee=0;Ee<E.length;Ee++)if(Ee>=b.length){b.push(ee),Pe=Ee;break}else if(b[Ee]===null){b[Ee]=ee,Pe=Ee;break}if(Pe===-1)break}let De=E[Pe];De&&De.connect(ee)}}let O=new N,Q=new N;function te(K,se,ee){O.setFromMatrixPosition(se.matrixWorld),Q.setFromMatrixPosition(ee.matrixWorld);let Pe=O.distanceTo(Q),De=se.projectionMatrix.elements,Ee=ee.projectionMatrix.elements,ot=De[14]/(De[10]-1),Be=De[14]/(De[10]+1),Je=(De[9]+1)/De[5],Xe=(De[9]-1)/De[5],ke=(De[8]-1)/De[0],dt=(Ee[8]+1)/Ee[0],mt=ot*ke,vt=ot*dt,St=Pe/(-ke+dt),it=St*-ke;if(se.matrixWorld.decompose(K.position,K.quaternion,K.scale),K.translateX(it),K.translateZ(St),K.matrixWorld.compose(K.position,K.quaternion,K.scale),K.matrixWorldInverse.copy(K.matrixWorld).invert(),De[10]===-1)K.projectionMatrix.copy(se.projectionMatrix),K.projectionMatrixInverse.copy(se.projectionMatrixInverse);else{let ft=ot+St,L=Be+St,Ft=mt-it,Ye=vt+(Pe-it),S=Je*Be/L*ft,p=Xe*Be/L*ft;K.projectionMatrix.makePerspective(Ft,Ye,S,p,ft,L),K.projectionMatrixInverse.copy(K.projectionMatrix).invert()}}function de(K,se){se===null?K.matrixWorld.copy(K.matrix):K.matrixWorld.multiplyMatrices(se.matrixWorld,K.matrix),K.matrixWorldInverse.copy(K.matrixWorld).invert()}this.updateCamera=function(K){if(s===null)return;let se=K.near,ee=K.far;m.texture!==null&&(m.depthNear>0&&(se=m.depthNear),m.depthFar>0&&(ee=m.depthFar)),F.near=I.near=T.near=se,F.far=I.far=T.far=ee,(Y!==F.near||Z!==F.far)&&(s.updateRenderState({depthNear:F.near,depthFar:F.far}),Y=F.near,Z=F.far),F.layers.mask=K.layers.mask|6,T.layers.mask=F.layers.mask&-5,I.layers.mask=F.layers.mask&-3;let Pe=K.parent,De=F.cameras;de(F,Pe);for(let Ee=0;Ee<De.length;Ee++)de(De[Ee],Pe);De.length===2?te(F,T,I):F.projectionMatrix.copy(T.projectionMatrix),me(K,F,Pe)};function me(K,se,ee){ee===null?K.matrix.copy(se.matrixWorld):(K.matrix.copy(ee.matrixWorld),K.matrix.invert(),K.matrix.multiply(se.matrixWorld)),K.matrix.decompose(K.position,K.quaternion,K.scale),K.updateMatrixWorld(!0),K.projectionMatrix.copy(se.projectionMatrix),K.projectionMatrixInverse.copy(se.projectionMatrixInverse),K.isPerspectiveCamera&&(K.fov=hr*2*Math.atan(1/K.projectionMatrix.elements[5]),K.zoom=1)}this.getCamera=function(){return F},this.getFoveation=function(){if(!(h===null&&g===null))return c},this.setFoveation=function(K){c=K,h!==null&&(h.fixedFoveation=K),g!==null&&g.fixedFoveation!==void 0&&(g.fixedFoveation=K)},this.hasDepthSensing=function(){return m.texture!==null},this.getDepthSensingMesh=function(){return m.getMesh(F)},this.getCameraTexture=function(K){return d[K]};let He=null;function nt(K,se){if(u=se.getViewerPose(l||a),_=se,u!==null){let ee=u.views;g!==null&&(e.setRenderTargetFramebuffer(y,g.framebuffer),e.setRenderTarget(y));let Pe=!1;ee.length!==F.cameras.length&&(F.cameras.length=0,Pe=!0);for(let Be=0;Be<ee.length;Be++){let Je=ee[Be],Xe=null;if(g!==null)Xe=g.getViewport(Je);else{let dt=f.getViewSubImage(h,Je);Xe=dt.viewport,Be===0&&(e.setRenderTargetTextures(y,dt.colorTexture,dt.depthStencilTexture),e.setRenderTarget(y))}let ke=R[Be];ke===void 0&&(ke=new Rt,ke.layers.enable(Be),ke.viewport=new tt,R[Be]=ke),ke.matrix.fromArray(Je.transform.matrix),ke.matrix.decompose(ke.position,ke.quaternion,ke.scale),ke.projectionMatrix.fromArray(Je.projectionMatrix),ke.projectionMatrixInverse.copy(ke.projectionMatrix).invert(),ke.viewport.set(Xe.x,Xe.y,Xe.width,Xe.height),Be===0&&(F.matrix.copy(ke.matrix),F.matrix.decompose(F.position,F.quaternion,F.scale)),Pe===!0&&F.cameras.push(ke)}let De=s.enabledFeatures;if(De&&De.includes("depth-sensing")&&s.depthUsage=="gpu-optimized"&&M){f=n.getBinding();let Be=f.getDepthInformation(ee[0]);Be&&Be.isValid&&Be.texture&&m.init(Be,s.renderState)}if(De&&De.includes("camera-access")&&M){e.state.unbindTexture(),f=n.getBinding();for(let Be=0;Be<ee.length;Be++){let Je=ee[Be].camera;if(Je){let Xe=d[Je];Xe||(Xe=new rs,d[Je]=Xe);let ke=f.getCameraImage(Je);Xe.sourceTexture=ke}}}}for(let ee=0;ee<E.length;ee++){let Pe=b[ee],De=E[ee];Pe!==null&&De!==void 0&&De.update(Pe,se,l||a)}He&&He(K,se),se.detectedPlanes&&n.dispatchEvent({type:"planesdetected",data:se}),_=null}let We=new Vl;We.setAnimationLoop(nt),this.setAnimationLoop=function(K){He=K},this.dispose=function(){}}},vp=new at,ql=new Ie;ql.set(-1,0,0,0,1,0,0,0,1);function yp(i,e){function t(m,d){m.matrixAutoUpdate===!0&&m.updateMatrix(),d.value.copy(m.matrix)}function n(m,d){d.color.getRGB(m.fogColor.value,La(i)),d.isFog?(m.fogNear.value=d.near,m.fogFar.value=d.far):d.isFogExp2&&(m.fogDensity.value=d.density)}function s(m,d,A,C,y){d.isNodeMaterial?d.uniformsNeedUpdate=!1:d.isMeshBasicMaterial?r(m,d):d.isMeshLambertMaterial?(r(m,d),d.envMap&&(m.envMapIntensity.value=d.envMapIntensity)):d.isMeshToonMaterial?(r(m,d),f(m,d)):d.isMeshPhongMaterial?(r(m,d),u(m,d),d.envMap&&(m.envMapIntensity.value=d.envMapIntensity)):d.isMeshStandardMaterial?(r(m,d),h(m,d),d.isMeshPhysicalMaterial&&g(m,d,y)):d.isMeshMatcapMaterial?(r(m,d),_(m,d)):d.isMeshDepthMaterial?r(m,d):d.isMeshDistanceMaterial?(r(m,d),M(m,d)):d.isMeshNormalMaterial?r(m,d):d.isLineBasicMaterial?(a(m,d),d.isLineDashedMaterial&&o(m,d)):d.isPointsMaterial?c(m,d,A,C):d.isSpriteMaterial?l(m,d):d.isShadowMaterial?(m.color.value.copy(d.color),m.opacity.value=d.opacity):d.isShaderMaterial&&(d.uniformsNeedUpdate=!1)}function r(m,d){m.opacity.value=d.opacity,d.color&&m.diffuse.value.copy(d.color),d.emissive&&m.emissive.value.copy(d.emissive).multiplyScalar(d.emissiveIntensity),d.map&&(m.map.value=d.map,t(d.map,m.mapTransform)),d.alphaMap&&(m.alphaMap.value=d.alphaMap,t(d.alphaMap,m.alphaMapTransform)),d.bumpMap&&(m.bumpMap.value=d.bumpMap,t(d.bumpMap,m.bumpMapTransform),m.bumpScale.value=d.bumpScale,d.side===Nt&&(m.bumpScale.value*=-1)),d.normalMap&&(m.normalMap.value=d.normalMap,t(d.normalMap,m.normalMapTransform),m.normalScale.value.copy(d.normalScale),d.side===Nt&&m.normalScale.value.negate()),d.displacementMap&&(m.displacementMap.value=d.displacementMap,t(d.displacementMap,m.displacementMapTransform),m.displacementScale.value=d.displacementScale,m.displacementBias.value=d.displacementBias),d.emissiveMap&&(m.emissiveMap.value=d.emissiveMap,t(d.emissiveMap,m.emissiveMapTransform)),d.specularMap&&(m.specularMap.value=d.specularMap,t(d.specularMap,m.specularMapTransform)),d.alphaTest>0&&(m.alphaTest.value=d.alphaTest);let A=e.get(d),C=A.envMap,y=A.envMapRotation;C&&(m.envMap.value=C,m.envMapRotation.value.setFromMatrix4(vp.makeRotationFromEuler(y)).transpose(),C.isCubeTexture&&C.isRenderTargetTexture===!1&&m.envMapRotation.value.premultiply(ql),m.reflectivity.value=d.reflectivity,m.ior.value=d.ior,m.refractionRatio.value=d.refractionRatio),d.lightMap&&(m.lightMap.value=d.lightMap,m.lightMapIntensity.value=d.lightMapIntensity,t(d.lightMap,m.lightMapTransform)),d.aoMap&&(m.aoMap.value=d.aoMap,m.aoMapIntensity.value=d.aoMapIntensity,t(d.aoMap,m.aoMapTransform))}function a(m,d){m.diffuse.value.copy(d.color),m.opacity.value=d.opacity,d.map&&(m.map.value=d.map,t(d.map,m.mapTransform))}function o(m,d){m.dashSize.value=d.dashSize,m.totalSize.value=d.dashSize+d.gapSize,m.scale.value=d.scale}function c(m,d,A,C){m.diffuse.value.copy(d.color),m.opacity.value=d.opacity,m.size.value=d.size*A,m.scale.value=C*.5,d.map&&(m.map.value=d.map,t(d.map,m.uvTransform)),d.alphaMap&&(m.alphaMap.value=d.alphaMap,t(d.alphaMap,m.alphaMapTransform)),d.alphaTest>0&&(m.alphaTest.value=d.alphaTest)}function l(m,d){m.diffuse.value.copy(d.color),m.opacity.value=d.opacity,m.rotation.value=d.rotation,d.map&&(m.map.value=d.map,t(d.map,m.mapTransform)),d.alphaMap&&(m.alphaMap.value=d.alphaMap,t(d.alphaMap,m.alphaMapTransform)),d.alphaTest>0&&(m.alphaTest.value=d.alphaTest)}function u(m,d){m.specular.value.copy(d.specular),m.shininess.value=Math.max(d.shininess,1e-4)}function f(m,d){d.gradientMap&&(m.gradientMap.value=d.gradientMap)}function h(m,d){m.metalness.value=d.metalness,d.metalnessMap&&(m.metalnessMap.value=d.metalnessMap,t(d.metalnessMap,m.metalnessMapTransform)),m.roughness.value=d.roughness,d.roughnessMap&&(m.roughnessMap.value=d.roughnessMap,t(d.roughnessMap,m.roughnessMapTransform)),d.envMap&&(m.envMapIntensity.value=d.envMapIntensity)}function g(m,d,A){m.ior.value=d.ior,d.sheen>0&&(m.sheenColor.value.copy(d.sheenColor).multiplyScalar(d.sheen),m.sheenRoughness.value=d.sheenRoughness,d.sheenColorMap&&(m.sheenColorMap.value=d.sheenColorMap,t(d.sheenColorMap,m.sheenColorMapTransform)),d.sheenRoughnessMap&&(m.sheenRoughnessMap.value=d.sheenRoughnessMap,t(d.sheenRoughnessMap,m.sheenRoughnessMapTransform))),d.clearcoat>0&&(m.clearcoat.value=d.clearcoat,m.clearcoatRoughness.value=d.clearcoatRoughness,d.clearcoatMap&&(m.clearcoatMap.value=d.clearcoatMap,t(d.clearcoatMap,m.clearcoatMapTransform)),d.clearcoatRoughnessMap&&(m.clearcoatRoughnessMap.value=d.clearcoatRoughnessMap,t(d.clearcoatRoughnessMap,m.clearcoatRoughnessMapTransform)),d.clearcoatNormalMap&&(m.clearcoatNormalMap.value=d.clearcoatNormalMap,t(d.clearcoatNormalMap,m.clearcoatNormalMapTransform),m.clearcoatNormalScale.value.copy(d.clearcoatNormalScale),d.side===Nt&&m.clearcoatNormalScale.value.negate())),d.dispersion>0&&(m.dispersion.value=d.dispersion),d.iridescence>0&&(m.iridescence.value=d.iridescence,m.iridescenceIOR.value=d.iridescenceIOR,m.iridescenceThicknessMinimum.value=d.iridescenceThicknessRange[0],m.iridescenceThicknessMaximum.value=d.iridescenceThicknessRange[1],d.iridescenceMap&&(m.iridescenceMap.value=d.iridescenceMap,t(d.iridescenceMap,m.iridescenceMapTransform)),d.iridescenceThicknessMap&&(m.iridescenceThicknessMap.value=d.iridescenceThicknessMap,t(d.iridescenceThicknessMap,m.iridescenceThicknessMapTransform))),d.transmission>0&&(m.transmission.value=d.transmission,m.transmissionSamplerMap.value=A.texture,m.transmissionSamplerSize.value.set(A.width,A.height),d.transmissionMap&&(m.transmissionMap.value=d.transmissionMap,t(d.transmissionMap,m.transmissionMapTransform)),m.thickness.value=d.thickness,d.thicknessMap&&(m.thicknessMap.value=d.thicknessMap,t(d.thicknessMap,m.thicknessMapTransform)),m.attenuationDistance.value=d.attenuationDistance,m.attenuationColor.value.copy(d.attenuationColor)),d.anisotropy>0&&(m.anisotropyVector.value.set(d.anisotropy*Math.cos(d.anisotropyRotation),d.anisotropy*Math.sin(d.anisotropyRotation)),d.anisotropyMap&&(m.anisotropyMap.value=d.anisotropyMap,t(d.anisotropyMap,m.anisotropyMapTransform))),m.specularIntensity.value=d.specularIntensity,m.specularColor.value.copy(d.specularColor),d.specularColorMap&&(m.specularColorMap.value=d.specularColorMap,t(d.specularColorMap,m.specularColorMapTransform)),d.specularIntensityMap&&(m.specularIntensityMap.value=d.specularIntensityMap,t(d.specularIntensityMap,m.specularIntensityMapTransform))}function _(m,d){d.matcap&&(m.matcap.value=d.matcap)}function M(m,d){let A=e.get(d).light;m.referencePosition.value.setFromMatrixPosition(A.matrixWorld),m.nearDistance.value=A.shadow.camera.near,m.farDistance.value=A.shadow.camera.far}return{refreshFogUniforms:n,refreshMaterialUniforms:s}}function Mp(i,e,t,n){let s={},r={},a=[],o=i.getParameter(i.MAX_UNIFORM_BUFFER_BINDINGS);function c(y,E){let b=E.program;n.uniformBlockBinding(y,b)}function l(y,E){let b=s[y.id];b===void 0&&(m(y),b=u(y),s[y.id]=b,y.addEventListener("dispose",A));let w=E.program;n.updateUBOMapping(y,w);let x=e.render.frame;r[y.id]!==x&&(h(y),r[y.id]=x)}function u(y){let E=f();y.__bindingPointIndex=E;let b=i.createBuffer(),w=y.__size,x=y.usage;return i.bindBuffer(i.UNIFORM_BUFFER,b),i.bufferData(i.UNIFORM_BUFFER,w,x),i.bindBuffer(i.UNIFORM_BUFFER,null),i.bindBufferBase(i.UNIFORM_BUFFER,E,b),b}function f(){for(let y=0;y<o;y++)if(a.indexOf(y)===-1)return a.push(y),y;return Ce("WebGLRenderer: Maximum number of simultaneously usable uniforms groups reached."),0}function h(y){let E=s[y.id],b=y.uniforms,w=y.__cache;i.bindBuffer(i.UNIFORM_BUFFER,E);for(let x=0,T=b.length;x<T;x++){let I=b[x];if(Array.isArray(I))for(let R=0,F=I.length;R<F;R++)g(I[R],x,R,w);else g(I,x,0,w)}i.bindBuffer(i.UNIFORM_BUFFER,null)}function g(y,E,b,w){if(M(y,E,b,w)===!0){let x=y.__offset,T=y.value;if(Array.isArray(T)){let I=0;for(let R=0;R<T.length;R++){let F=T[R],Y=d(F);_(F,y.__data,I),typeof F!="number"&&typeof F!="boolean"&&!F.isMatrix3&&!ArrayBuffer.isView(F)&&(I+=Y.storage/Float32Array.BYTES_PER_ELEMENT)}}else _(T,y.__data,0);i.bufferSubData(i.UNIFORM_BUFFER,x,y.__data)}}function _(y,E,b){typeof y=="number"||typeof y=="boolean"?E[0]=y:y.isMatrix3?(E[0]=y.elements[0],E[1]=y.elements[1],E[2]=y.elements[2],E[3]=0,E[4]=y.elements[3],E[5]=y.elements[4],E[6]=y.elements[5],E[7]=0,E[8]=y.elements[6],E[9]=y.elements[7],E[10]=y.elements[8],E[11]=0):ArrayBuffer.isView(y)?E.set(new y.constructor(y.buffer,y.byteOffset,E.length)):y.toArray(E,b)}function M(y,E,b,w){let x=y.value,T=E+"_"+b;if(w[T]===void 0)return typeof x=="number"||typeof x=="boolean"?w[T]=x:ArrayBuffer.isView(x)?w[T]=x.slice():w[T]=x.clone(),!0;{let I=w[T];if(typeof x=="number"||typeof x=="boolean"){if(I!==x)return w[T]=x,!0}else{if(ArrayBuffer.isView(x))return!0;if(I.equals(x)===!1)return I.copy(x),!0}}return!1}function m(y){let E=y.uniforms,b=0,w=16;for(let T=0,I=E.length;T<I;T++){let R=Array.isArray(E[T])?E[T]:[E[T]];for(let F=0,Y=R.length;F<Y;F++){let Z=R[F],z=Array.isArray(Z.value)?Z.value:[Z.value];for(let X=0,H=z.length;X<H;X++){let O=z[X],Q=d(O),te=b%w,de=te%Q.boundary,me=te+de;b+=de,me!==0&&w-me<Q.storage&&(b+=w-me),Z.__data=new Float32Array(Q.storage/Float32Array.BYTES_PER_ELEMENT),Z.__offset=b,b+=Q.storage}}}let x=b%w;return x>0&&(b+=w-x),y.__size=b,y.__cache={},this}function d(y){let E={boundary:0,storage:0};return typeof y=="number"||typeof y=="boolean"?(E.boundary=4,E.storage=4):y.isVector2?(E.boundary=8,E.storage=8):y.isVector3||y.isColor?(E.boundary=16,E.storage=12):y.isVector4?(E.boundary=16,E.storage=16):y.isMatrix3?(E.boundary=48,E.storage=48):y.isMatrix4?(E.boundary=64,E.storage=64):y.isTexture?we("WebGLRenderer: Texture samplers can not be part of an uniforms group."):ArrayBuffer.isView(y)?(E.boundary=16,E.storage=y.byteLength):we("WebGLRenderer: Unsupported uniform value type.",y),E}function A(y){let E=y.target;E.removeEventListener("dispose",A);let b=a.indexOf(E.__bindingPointIndex);a.splice(b,1),i.deleteBuffer(s[E.id]),delete s[E.id],delete r[E.id]}function C(){for(let y in s)i.deleteBuffer(s[y]);a=[],s={},r={}}return{bind:c,update:l,dispose:C}}var Sp=new Uint16Array([12469,15057,12620,14925,13266,14620,13807,14376,14323,13990,14545,13625,14713,13328,14840,12882,14931,12528,14996,12233,15039,11829,15066,11525,15080,11295,15085,10976,15082,10705,15073,10495,13880,14564,13898,14542,13977,14430,14158,14124,14393,13732,14556,13410,14702,12996,14814,12596,14891,12291,14937,11834,14957,11489,14958,11194,14943,10803,14921,10506,14893,10278,14858,9960,14484,14039,14487,14025,14499,13941,14524,13740,14574,13468,14654,13106,14743,12678,14818,12344,14867,11893,14889,11509,14893,11180,14881,10751,14852,10428,14812,10128,14765,9754,14712,9466,14764,13480,14764,13475,14766,13440,14766,13347,14769,13070,14786,12713,14816,12387,14844,11957,14860,11549,14868,11215,14855,10751,14825,10403,14782,10044,14729,9651,14666,9352,14599,9029,14967,12835,14966,12831,14963,12804,14954,12723,14936,12564,14917,12347,14900,11958,14886,11569,14878,11247,14859,10765,14828,10401,14784,10011,14727,9600,14660,9289,14586,8893,14508,8533,15111,12234,15110,12234,15104,12216,15092,12156,15067,12010,15028,11776,14981,11500,14942,11205,14902,10752,14861,10393,14812,9991,14752,9570,14682,9252,14603,8808,14519,8445,14431,8145,15209,11449,15208,11451,15202,11451,15190,11438,15163,11384,15117,11274,15055,10979,14994,10648,14932,10343,14871,9936,14803,9532,14729,9218,14645,8742,14556,8381,14461,8020,14365,7603,15273,10603,15272,10607,15267,10619,15256,10631,15231,10614,15182,10535,15118,10389,15042,10167,14963,9787,14883,9447,14800,9115,14710,8665,14615,8318,14514,7911,14411,7507,14279,7198,15314,9675,15313,9683,15309,9712,15298,9759,15277,9797,15229,9773,15166,9668,15084,9487,14995,9274,14898,8910,14800,8539,14697,8234,14590,7790,14479,7409,14367,7067,14178,6621,15337,8619,15337,8631,15333,8677,15325,8769,15305,8871,15264,8940,15202,8909,15119,8775,15022,8565,14916,8328,14804,8009,14688,7614,14569,7287,14448,6888,14321,6483,14088,6171,15350,7402,15350,7419,15347,7480,15340,7613,15322,7804,15287,7973,15229,8057,15148,8012,15046,7846,14933,7611,14810,7357,14682,7069,14552,6656,14421,6316,14251,5948,14007,5528,15356,5942,15356,5977,15353,6119,15348,6294,15332,6551,15302,6824,15249,7044,15171,7122,15070,7050,14949,6861,14818,6611,14679,6349,14538,6067,14398,5651,14189,5311,13935,4958,15359,4123,15359,4153,15356,4296,15353,4646,15338,5160,15311,5508,15263,5829,15188,6042,15088,6094,14966,6001,14826,5796,14678,5543,14527,5287,14377,4985,14133,4586,13869,4257,15360,1563,15360,1642,15358,2076,15354,2636,15341,3350,15317,4019,15273,4429,15203,4732,15105,4911,14981,4932,14836,4818,14679,4621,14517,4386,14359,4156,14083,3795,13808,3437,15360,122,15360,137,15358,285,15355,636,15344,1274,15322,2177,15281,2765,15215,3223,15120,3451,14995,3569,14846,3567,14681,3466,14511,3305,14344,3121,14037,2800,13753,2467,15360,0,15360,1,15359,21,15355,89,15346,253,15325,479,15287,796,15225,1148,15133,1492,15008,1749,14856,1882,14685,1886,14506,1783,14324,1608,13996,1398,13702,1183]),mn=null;function bp(){return mn===null&&(mn=new pr(Sp,16,16,Yn,It),mn.name="DFG_LUT",mn.minFilter=bt,mn.magFilter=bt,mn.wrapS=cn,mn.wrapT=cn,mn.generateMipmaps=!1,mn.needsUpdate=!0),mn}var b0=class{constructor(e={}){let{canvas:t=dl(),context:n=null,depth:s=!0,stencil:r=!1,alpha:a=!1,antialias:o=!1,premultipliedAlpha:c=!0,preserveDrawingBuffer:l=!1,powerPreference:u="default",failIfMajorPerformanceCaveat:f=!1,reversedDepthBuffer:h=!1,outputBufferType:g=Ht}=e;this.isWebGLRenderer=!0;let _;if(n!==null){if(typeof WebGLRenderingContext<"u"&&n instanceof WebGLRenderingContext)throw new Error("THREE.WebGLRenderer: WebGL 1 is not supported since r163.");_=n.getContextAttributes().alpha}else _=a;let M=g,m=new Set([Vr,zr,Br]),d=new Set([Ht,en,Ii,Li,Fr,Or]),A=new Uint32Array(4),C=new Int32Array(4),y=new N,E=null,b=null,w=[],x=[],T=null;this.domElement=t,this.debug={checkShaderErrors:!0,onShaderError:null},this.autoClear=!0,this.autoClearColor=!0,this.autoClearDepth=!0,this.autoClearStencil=!0,this.sortObjects=!0,this.clippingPlanes=[],this.localClippingEnabled=!1,this.toneMapping=jt,this.toneMappingExposure=1,this.transmissionResolutionScale=1;let I=this,R=!1,F=null,Y=null,Z=null,z=null;this._outputColorSpace=Dt;let X=0,H=0,O=null,Q=-1,te=null,de=new tt,me=new tt,He=null,nt=new Le(0),We=0,K=t.width,se=t.height,ee=1,Pe=null,De=null,Ee=new tt(0,0,K,se),ot=new tt(0,0,K,se),Be=!1,Je=new ts,Xe=!1,ke=!1,dt=new at,mt=new N,vt=new tt,St={background:null,fog:null,environment:null,overrideMaterial:null,isScene:!0},it=!1;function ft(){return O===null?ee:1}let L=n;function Ft(v,D){return t.getContext(v,D)}try{let v={alpha:!0,depth:s,stencil:r,antialias:o,premultipliedAlpha:c,preserveDrawingBuffer:l,powerPreference:u,failIfMajorPerformanceCaveat:f};if("setAttribute"in t&&t.setAttribute("data-engine",`three.js r${"185"}`),t.addEventListener("webglcontextlost",st,!1),t.addEventListener("webglcontextrestored",Qe,!1),t.addEventListener("webglcontextcreationerror",sn,!1),L===null){let D="webgl2";if(L=Ft(D,v),L===null)throw Ft(D)?new Error("THREE.WebGLRenderer: Error creating WebGL context with your selected attributes."):new Error("THREE.WebGLRenderer: Error creating WebGL context.")}}catch(v){throw Ce("WebGLRenderer: "+v.message),v}let Ye,S,p,U,k,W,ne,re,q,$,ae,Me,ce,oe,Te,Ae,Ue,P,ie,J,le,pe,j;function ye(){Ye=new Rd(L),Ye.init(),le=new gp(L,Ye),S=new Md(L,Ye,e,le),p=new pp(L,Ye),S.reversedDepthBuffer&&h&&p.buffers.depth.setReversed(!0),Y=L.createFramebuffer(),Z=L.createFramebuffer(),z=L.createFramebuffer(),U=new Ld(L),k=new ep,W=new mp(L,Ye,p,k,S,le,U),ne=new Cd(I),re=new Fc(L),pe=new vd(L,re),q=new Pd(L,re,U,pe),$=new Ud(L,q,re,pe,U),P=new Dd(L,S,W),Te=new Sd(k),ae=new jf(I,ne,Ye,S,pe,Te),Me=new yp(I,k),ce=new np,oe=new lp(Ye),Ue=new xd(I,ne,p,$,_,c),Ae=new fp(I,$,S),j=new Mp(L,U,S,p),ie=new yd(L,Ye,U),J=new Id(L,Ye,U),U.programs=ae.programs,I.capabilities=S,I.extensions=Ye,I.properties=k,I.renderLists=ce,I.shadowMap=Ae,I.state=p,I.info=U}ye(),M!==Ht&&(T=new Fd(M,t.width,t.height,o,s,r));let xe=new to(I,L);this.xr=xe,this.getContext=function(){return L},this.getContextAttributes=function(){return L.getContextAttributes()},this.forceContextLoss=function(){let v=Ye.get("WEBGL_lose_context");v&&v.loseContext()},this.forceContextRestore=function(){let v=Ye.get("WEBGL_lose_context");v&&v.restoreContext()},this.getPixelRatio=function(){return ee},this.setPixelRatio=function(v){v!==void 0&&(ee=v,this.setSize(K,se,!1))},this.getSize=function(v){return v.set(K,se)},this.setSize=function(v,D,G=!0){if(xe.isPresenting){we("WebGLRenderer: Can't change size while VR device is presenting.");return}K=v,se=D,t.width=Math.floor(v*ee),t.height=Math.floor(D*ee),G===!0&&(t.style.width=v+"px",t.style.height=D+"px"),T!==null&&T.setSize(t.width,t.height),this.setViewport(0,0,v,D)},this.getDrawingBufferSize=function(v){return v.set(K*ee,se*ee).floor()},this.setDrawingBufferSize=function(v,D,G){K=v,se=D,ee=G,t.width=Math.floor(v*G),t.height=Math.floor(D*G),this.setViewport(0,0,v,D)},this.setEffects=function(v){if(M===Ht){Ce("WebGLRenderer: setEffects() requires outputBufferType set to HalfFloatType or FloatType.");return}if(v){for(let D=0;D<v.length;D++)if(v[D].isOutputPass===!0){we("WebGLRenderer: OutputPass is not needed in setEffects(). Tone mapping and color space conversion are applied automatically.");break}}T.setEffects(v||[])},this.getCurrentViewport=function(v){return v.copy(de)},this.getViewport=function(v){return v.copy(Ee)},this.setViewport=function(v,D,G,B){v.isVector4?Ee.set(v.x,v.y,v.z,v.w):Ee.set(v,D,G,B),p.viewport(de.copy(Ee).multiplyScalar(ee).round())},this.getScissor=function(v){return v.copy(ot)},this.setScissor=function(v,D,G,B){v.isVector4?ot.set(v.x,v.y,v.z,v.w):ot.set(v,D,G,B),p.scissor(me.copy(ot).multiplyScalar(ee).round())},this.getScissorTest=function(){return Be},this.setScissorTest=function(v){p.setScissorTest(Be=v)},this.setOpaqueSort=function(v){Pe=v},this.setTransparentSort=function(v){De=v},this.getClearColor=function(v){return v.copy(Ue.getClearColor())},this.setClearColor=function(){Ue.setClearColor(...arguments)},this.getClearAlpha=function(){return Ue.getClearAlpha()},this.setClearAlpha=function(){Ue.setClearAlpha(...arguments)},this.clear=function(v=!0,D=!0,G=!0){let B=0;if(v){let V=!1;if(O!==null){let fe=O.texture.format;V=m.has(fe)}if(V){let fe=O.texture.type,_e=d.has(fe),ue=Ue.getClearColor(),ve=Ue.getClearAlpha(),Se=ue.r,Ne=ue.g,Oe=ue.b;_e?(A[0]=Se,A[1]=Ne,A[2]=Oe,A[3]=ve,L.clearBufferuiv(L.COLOR,0,A)):(C[0]=Se,C[1]=Ne,C[2]=Oe,C[3]=ve,L.clearBufferiv(L.COLOR,0,C))}else B|=L.COLOR_BUFFER_BIT}D&&(B|=L.DEPTH_BUFFER_BIT,this.state.buffers.depth.setMask(!0)),G&&(B|=L.STENCIL_BUFFER_BIT,this.state.buffers.stencil.setMask(4294967295)),B!==0&&L.clear(B)},this.clearColor=function(){this.clear(!0,!1,!1)},this.clearDepth=function(){this.clear(!1,!0,!1)},this.clearStencil=function(){this.clear(!1,!1,!0)},this.setNodesHandler=function(v){v.setRenderer(this),F=v},this.dispose=function(){t.removeEventListener("webglcontextlost",st,!1),t.removeEventListener("webglcontextrestored",Qe,!1),t.removeEventListener("webglcontextcreationerror",sn,!1),Ue.dispose(),ce.dispose(),oe.dispose(),k.dispose(),ne.dispose(),$.dispose(),pe.dispose(),j.dispose(),ae.dispose(),xe.dispose(),xe.removeEventListener("sessionstart",ro),xe.removeEventListener("sessionend",ao),Jn.stop()};function st(v){v.preventDefault(),Ia("WebGLRenderer: Context Lost."),R=!0}function Qe(){Ia("WebGLRenderer: Context Restored."),R=!1;let v=U.autoReset,D=Ae.enabled,G=Ae.autoUpdate,B=Ae.needsUpdate,V=Ae.type;ye(),U.autoReset=v,Ae.enabled=D,Ae.autoUpdate=G,Ae.needsUpdate=B,Ae.type=V}function sn(v){Ce("WebGLRenderer: A WebGL context could not be created. Reason: ",v.statusMessage)}function rn(v){let D=v.target;D.removeEventListener("dispose",rn),Zl(D)}function Zl(v){Jl(v),k.remove(v)}function Jl(v){let D=k.get(v).programs;D!==void 0&&(D.forEach(function(G){ae.releaseProgram(G)}),v.isShaderMaterial&&ae.releaseShaderCache(v))}this.renderBufferDirect=function(v,D,G,B,V,fe){D===null&&(D=St);let _e=V.isMesh&&V.matrixWorld.determinantAffine()<0,ue=Ql(v,D,G,B,V);p.setMaterial(B,_e);let ve=G.index,Se=1;if(B.wireframe===!0){if(ve=q.getWireframeAttribute(G),ve===void 0)return;Se=2}let Ne=G.drawRange,Oe=G.attributes.position,be=Ne.start*Se,Ze=(Ne.start+Ne.count)*Se;fe!==null&&(be=Math.max(be,fe.start*Se),Ze=Math.min(Ze,(fe.start+fe.count)*Se)),ve!==null?(be=Math.max(be,0),Ze=Math.min(Ze,ve.count)):Oe!=null&&(be=Math.max(be,0),Ze=Math.min(Ze,Oe.count));let lt=Ze-be;if(lt<0||lt===1/0)return;pe.setup(V,B,ue,G,ve);let rt,$e=ie;if(ve!==null&&(rt=re.get(ve),$e=J,$e.setIndex(rt)),V.isMesh)B.wireframe===!0?(p.setLineWidth(B.wireframeLinewidth*ft()),$e.setMode(L.LINES)):$e.setMode(L.TRIANGLES);else if(V.isLine){let At=B.linewidth;At===void 0&&(At=1),p.setLineWidth(At*ft()),V.isLineSegments?$e.setMode(L.LINES):V.isLineLoop?$e.setMode(L.LINE_LOOP):$e.setMode(L.LINE_STRIP)}else V.isPoints?$e.setMode(L.POINTS):V.isSprite&&$e.setMode(L.TRIANGLES);if(V.isBatchedMesh)if(Ye.get("WEBGL_multi_draw"))$e.renderMultiDraw(V._multiDrawStarts,V._multiDrawCounts,V._multiDrawCount);else{let At=V._multiDrawStarts,ge=V._multiDrawCounts,Bt=V._multiDrawCount,Ge=ve?re.get(ve).bytesPerElement:1,Wt=k.get(B).currentProgram.getUniforms();for(let an=0;an<Bt;an++)Wt.setValue(L,"_gl_DrawID",an),$e.render(At[an]/Ge,ge[an])}else if(V.isInstancedMesh)$e.renderInstances(be,lt,V.count);else if(G.isInstancedBufferGeometry){let At=G._maxInstanceCount!==void 0?G._maxInstanceCount:1/0,ge=Math.min(G.instanceCount,At);$e.renderInstances(be,lt,ge)}else $e.render(be,lt)};function so(v,D,G){v.transparent===!0&&v.side===qt&&v.forceSinglePass===!1?(v.side=Nt,v.needsUpdate=!0,Cs(v,D,G),v.side=bn,v.needsUpdate=!0,Cs(v,D,G),v.side=qt):Cs(v,D,G)}this.compile=function(v,D,G=null){G===null&&(G=v),b=oe.get(G),b.init(D),x.push(b),G.traverseVisible(function(V){V.isLight&&V.layers.test(D.layers)&&(b.pushLight(V),V.castShadow&&b.pushShadow(V))}),v!==G&&v.traverseVisible(function(V){V.isLight&&V.layers.test(D.layers)&&(b.pushLight(V),V.castShadow&&b.pushShadow(V))}),b.setupLights();let B=new Set;return v.traverse(function(V){if(!(V.isMesh||V.isPoints||V.isLine||V.isSprite))return;let fe=V.material;if(fe)if(Array.isArray(fe))for(let _e=0;_e<fe.length;_e++){let ue=fe[_e];so(ue,G,V),B.add(ue)}else so(fe,G,V),B.add(fe)}),b=x.pop(),B},this.compileAsync=function(v,D,G=null){let B=this.compile(v,D,G);return new Promise(V=>{function fe(){if(B.forEach(function(_e){k.get(_e).currentProgram.isReady()&&B.delete(_e)}),B.size===0){V(v);return}setTimeout(fe,10)}Ye.get("KHR_parallel_shader_compile")!==null?fe():setTimeout(fe,10)})};let P0=null;function $l(v){P0&&P0(v)}function ro(){Jn.stop()}function ao(){Jn.start()}let Jn=new Vl;Jn.setAnimationLoop($l),typeof self<"u"&&Jn.setContext(self),this.setAnimationLoop=function(v){P0=v,xe.setAnimationLoop(v),v===null?Jn.stop():Jn.start()},xe.addEventListener("sessionstart",ro),xe.addEventListener("sessionend",ao),this.render=function(v,D){if(D!==void 0&&D.isCamera!==!0){Ce("WebGLRenderer.render: camera is not an instance of THREE.Camera.");return}if(R===!0)return;F!==null&&F.renderStart(v,D);let G=xe.enabled===!0&&xe.isPresenting===!0,B=T!==null&&(O===null||G)&&T.begin(I,O);if(v.matrixWorldAutoUpdate===!0&&v.updateMatrixWorld(),D.parent===null&&D.matrixWorldAutoUpdate===!0&&D.updateMatrixWorld(),xe.enabled===!0&&xe.isPresenting===!0&&(T===null||T.isCompositing()===!1)&&(xe.cameraAutoUpdate===!0&&xe.updateCamera(D),D=xe.getCamera()),v.isScene===!0&&v.onBeforeRender(I,v,D,O),b=oe.get(v,x.length),b.init(D),b.state.textureUnits=W.getTextureUnits(),x.push(b),dt.multiplyMatrices(D.projectionMatrix,D.matrixWorldInverse),Je.setFromProjectionMatrix(dt,Qt,D.reversedDepth),ke=this.localClippingEnabled,Xe=Te.init(this.clippingPlanes,ke),E=ce.get(v,w.length),E.init(),w.push(E),xe.enabled===!0&&xe.isPresenting===!0){let _e=I.xr.getDepthSensingMesh();_e!==null&&I0(_e,D,-1/0,I.sortObjects)}I0(v,D,0,I.sortObjects),E.finish(),I.sortObjects===!0&&E.sort(Pe,De,D.reversedDepth),it=xe.enabled===!1||xe.isPresenting===!1||xe.hasDepthSensing()===!1,it&&Ue.addToRenderList(E,v),this.info.render.frame++,this.info.autoReset===!0&&this.info.reset(),Xe===!0&&Te.beginShadows();let V=b.state.shadowsArray;if(Ae.render(V,v,D),Xe===!0&&Te.endShadows(),(B&&T.hasRenderPass())===!1){let _e=E.opaque,ue=E.transmissive;if(b.setupLights(),D.isArrayCamera){let ve=D.cameras;if(ue.length>0)for(let Se=0,Ne=ve.length;Se<Ne;Se++){let Oe=ve[Se];lo(_e,ue,v,Oe)}it&&Ue.render(v);for(let Se=0,Ne=ve.length;Se<Ne;Se++){let Oe=ve[Se];oo(E,v,Oe,Oe.viewport)}}else ue.length>0&&lo(_e,ue,v,D),it&&Ue.render(v),oo(E,v,D)}O!==null&&H===0&&(W.updateMultisampleRenderTarget(O),W.updateRenderTargetMipmap(O)),B&&T.end(I),v.isScene===!0&&v.onAfterRender(I,v,D),pe.resetDefaultState(),Q=-1,te=null,x.pop(),x.length>0?(b=x[x.length-1],W.setTextureUnits(b.state.textureUnits),Xe===!0&&Te.setGlobalState(I.clippingPlanes,b.state.camera)):b=null,w.pop(),w.length>0?E=w[w.length-1]:E=null,F!==null&&F.renderEnd()};function I0(v,D,G,B){if(v.visible===!1)return;if(v.layers.test(D.layers)){if(v.isGroup)G=v.renderOrder;else if(v.isLOD)v.autoUpdate===!0&&v.update(D);else if(v.isLightProbeGrid)b.pushLightProbeGrid(v);else if(v.isLight)b.pushLight(v),v.castShadow&&b.pushShadow(v);else if(v.isSprite){if(!v.frustumCulled||Je.intersectsSprite(v)){B&&vt.setFromMatrixPosition(v.matrixWorld).applyMatrix4(dt);let _e=$.update(v),ue=v.material;ue.visible&&E.push(v,_e,ue,G,vt.z,null)}}else if((v.isMesh||v.isLine||v.isPoints)&&(!v.frustumCulled||Je.intersectsObject(v))){let _e=$.update(v),ue=v.material;if(B&&(v.boundingSphere!==void 0?(v.boundingSphere===null&&v.computeBoundingSphere(),vt.copy(v.boundingSphere.center)):(_e.boundingSphere===null&&_e.computeBoundingSphere(),vt.copy(_e.boundingSphere.center)),vt.applyMatrix4(v.matrixWorld).applyMatrix4(dt)),Array.isArray(ue)){let ve=_e.groups;for(let Se=0,Ne=ve.length;Se<Ne;Se++){let Oe=ve[Se],be=ue[Oe.materialIndex];be&&be.visible&&E.push(v,_e,be,G,vt.z,Oe)}}else ue.visible&&E.push(v,_e,ue,G,vt.z,null)}}let fe=v.children;for(let _e=0,ue=fe.length;_e<ue;_e++)I0(fe[_e],D,G,B)}function oo(v,D,G,B){let{opaque:V,transmissive:fe,transparent:_e}=v;b.setupLightsView(G),Xe===!0&&Te.setGlobalState(I.clippingPlanes,G),B&&p.viewport(de.copy(B)),V.length>0&&ws(V,D,G),fe.length>0&&ws(fe,D,G),_e.length>0&&ws(_e,D,G),p.buffers.depth.setTest(!0),p.buffers.depth.setMask(!0),p.buffers.color.setMask(!0),p.setPolygonOffset(!1)}function lo(v,D,G,B){if((G.isScene===!0?G.overrideMaterial:null)!==null)return;if(b.state.transmissionRenderTarget[B.id]===void 0){let be=Ye.has("EXT_color_buffer_half_float")||Ye.has("EXT_color_buffer_float");b.state.transmissionRenderTarget[B.id]=new gt(1,1,{generateMipmaps:!0,type:be?It:Ht,minFilter:Xn,samples:Math.max(4,S.samples),stencilBuffer:r,resolveDepthBuffer:!1,resolveStencilBuffer:!1,colorSpace:ze.workingColorSpace})}let fe=b.state.transmissionRenderTarget[B.id],_e=B.viewport||de;fe.setSize(_e.z*I.transmissionResolutionScale,_e.w*I.transmissionResolutionScale);let ue=I.getRenderTarget(),ve=I.getActiveCubeFace(),Se=I.getActiveMipmapLevel();I.setRenderTarget(fe),I.getClearColor(nt),We=I.getClearAlpha(),We<1&&I.setClearColor(16777215,.5),I.clear(),it&&Ue.render(G);let Ne=I.toneMapping;I.toneMapping=jt;let Oe=B.viewport;if(B.viewport!==void 0&&(B.viewport=void 0),b.setupLightsView(B),Xe===!0&&Te.setGlobalState(I.clippingPlanes,B),ws(v,G,B),W.updateMultisampleRenderTarget(fe),W.updateRenderTargetMipmap(fe),Ye.has("WEBGL_multisampled_render_to_texture")===!1){let be=!1;for(let Ze=0,lt=D.length;Ze<lt;Ze++){let rt=D[Ze],{object:$e,geometry:At,material:ge,group:Bt}=rt;if(ge.side===qt&&$e.layers.test(B.layers)){let Ge=ge.side;ge.side=Nt,ge.needsUpdate=!0,co($e,G,B,At,ge,Bt),ge.side=Ge,ge.needsUpdate=!0,be=!0}}be===!0&&(W.updateMultisampleRenderTarget(fe),W.updateRenderTargetMipmap(fe))}I.setRenderTarget(ue,ve,Se),I.setClearColor(nt,We),Oe!==void 0&&(B.viewport=Oe),I.toneMapping=Ne}function ws(v,D,G){let B=D.isScene===!0?D.overrideMaterial:null;for(let V=0,fe=v.length;V<fe;V++){let _e=v[V],{object:ue,geometry:ve,group:Se}=_e,Ne=_e.material;Ne.allowOverride===!0&&B!==null&&(Ne=B),ue.layers.test(G.layers)&&co(ue,D,G,ve,Ne,Se)}}function co(v,D,G,B,V,fe){v.onBeforeRender(I,D,G,B,V,fe),v.modelViewMatrix.multiplyMatrices(G.matrixWorldInverse,v.matrixWorld),v.normalMatrix.getNormalMatrix(v.modelViewMatrix),V.onBeforeRender(I,D,G,B,v,fe),V.transparent===!0&&V.side===qt&&V.forceSinglePass===!1?(V.side=Nt,V.needsUpdate=!0,I.renderBufferDirect(G,D,B,V,v,fe),V.side=bn,V.needsUpdate=!0,I.renderBufferDirect(G,D,B,V,v,fe),V.side=qt):I.renderBufferDirect(G,D,B,V,v,fe),v.onAfterRender(I,D,G,B,V,fe)}function Cs(v,D,G){D.isScene!==!0&&(D=St);let B=k.get(v),V=b.state.lights,fe=b.state.shadowsArray,_e=V.state.version,ue=ae.getParameters(v,V.state,fe,D,G,b.state.lightProbeGridArray),ve=ae.getProgramCacheKey(ue),Se=B.programs;B.environment=v.isMeshStandardMaterial||v.isMeshLambertMaterial||v.isMeshPhongMaterial?D.environment:null,B.fog=D.fog;let Ne=v.isMeshStandardMaterial||v.isMeshLambertMaterial&&!v.envMap||v.isMeshPhongMaterial&&!v.envMap;B.envMap=ne.get(v.envMap||B.environment,Ne),B.envMapRotation=B.environment!==null&&v.envMap===null?D.environmentRotation:v.envMapRotation,Se===void 0&&(v.addEventListener("dispose",rn),Se=new Map,B.programs=Se);let Oe=Se.get(ve);if(Oe!==void 0){if(B.currentProgram===Oe&&B.lightsStateVersion===_e)return uo(v,ue),Oe}else ue.uniforms=ae.getUniforms(v),F!==null&&v.isNodeMaterial&&F.build(v,G,ue),v.onBeforeCompile(ue,I),Oe=ae.acquireProgram(ue,ve),Se.set(ve,Oe),B.uniforms=ue.uniforms;let be=B.uniforms;return(!v.isShaderMaterial&&!v.isRawShaderMaterial||v.clipping===!0)&&(be.clippingPlanes=Te.uniform),uo(v,ue),B.needsLights=ec(v),B.lightsStateVersion=_e,B.needsLights&&(be.ambientLightColor.value=V.state.ambient,be.lightProbe.value=V.state.probe,be.directionalLights.value=V.state.directional,be.directionalLightShadows.value=V.state.directionalShadow,be.spotLights.value=V.state.spot,be.spotLightShadows.value=V.state.spotShadow,be.rectAreaLights.value=V.state.rectArea,be.ltc_1.value=V.state.rectAreaLTC1,be.ltc_2.value=V.state.rectAreaLTC2,be.pointLights.value=V.state.point,be.pointLightShadows.value=V.state.pointShadow,be.hemisphereLights.value=V.state.hemi,be.directionalShadowMatrix.value=V.state.directionalShadowMatrix,be.spotLightMatrix.value=V.state.spotLightMatrix,be.spotLightMap.value=V.state.spotLightMap,be.pointShadowMatrix.value=V.state.pointShadowMatrix),B.lightProbeGrid=b.state.lightProbeGridArray.length>0,B.currentProgram=Oe,B.uniformsList=null,Oe}function ho(v){if(v.uniformsList===null){let D=v.currentProgram.getUniforms();v.uniformsList=Ui.seqWithValue(D.seq,v.uniforms)}return v.uniformsList}function uo(v,D){let G=k.get(v);G.outputColorSpace=D.outputColorSpace,G.batching=D.batching,G.batchingColor=D.batchingColor,G.instancing=D.instancing,G.instancingColor=D.instancingColor,G.instancingMorph=D.instancingMorph,G.skinning=D.skinning,G.morphTargets=D.morphTargets,G.morphNormals=D.morphNormals,G.morphColors=D.morphColors,G.morphTargetsCount=D.morphTargetsCount,G.numClippingPlanes=D.numClippingPlanes,G.numIntersection=D.numClipIntersection,G.vertexAlphas=D.vertexAlphas,G.vertexTangents=D.vertexTangents,G.toneMapping=D.toneMapping}function Kl(v,D){if(v.length===0)return null;if(v.length===1)return v[0].texture!==null?v[0]:null;y.setFromMatrixPosition(D.matrixWorld);for(let G=0,B=v.length;G<B;G++){let V=v[G];if(V.texture!==null&&V.boundingBox.containsPoint(y))return V}return null}function Ql(v,D,G,B,V){D.isScene!==!0&&(D=St),W.resetTextureUnits();let fe=D.fog,_e=B.isMeshStandardMaterial||B.isMeshLambertMaterial||B.isMeshPhongMaterial?D.environment:null,ue=O===null?I.outputColorSpace:O.isXRRenderTarget===!0?O.texture.colorSpace:ze.workingColorSpace,ve=B.isMeshStandardMaterial||B.isMeshLambertMaterial&&!B.envMap||B.isMeshPhongMaterial&&!B.envMap,Se=ne.get(B.envMap||_e,ve),Ne=B.vertexColors===!0&&!!G.attributes.color&&G.attributes.color.itemSize===4,Oe=!!G.attributes.tangent&&(!!B.normalMap||B.anisotropy>0),be=!!G.morphAttributes.position,Ze=!!G.morphAttributes.normal,lt=!!G.morphAttributes.color,rt=jt;B.toneMapped&&(O===null||O.isXRRenderTarget===!0)&&(rt=I.toneMapping);let $e=G.morphAttributes.position||G.morphAttributes.normal||G.morphAttributes.color,At=$e!==void 0?$e.length:0,ge=k.get(B),Bt=b.state.lights;if(Xe===!0&&(ke===!0||v!==te)){let je=v===te&&B.id===Q;Te.setState(B,v,je)}let Ge=!1;B.version===ge.__version?(ge.needsLights&&ge.lightsStateVersion!==Bt.state.version||ge.outputColorSpace!==ue||V.isBatchedMesh&&ge.batching===!1||!V.isBatchedMesh&&ge.batching===!0||V.isBatchedMesh&&ge.batchingColor===!0&&V.colorTexture===null||V.isBatchedMesh&&ge.batchingColor===!1&&V.colorTexture!==null||V.isInstancedMesh&&ge.instancing===!1||!V.isInstancedMesh&&ge.instancing===!0||V.isSkinnedMesh&&ge.skinning===!1||!V.isSkinnedMesh&&ge.skinning===!0||V.isInstancedMesh&&ge.instancingColor===!0&&V.instanceColor===null||V.isInstancedMesh&&ge.instancingColor===!1&&V.instanceColor!==null||V.isInstancedMesh&&ge.instancingMorph===!0&&V.morphTexture===null||V.isInstancedMesh&&ge.instancingMorph===!1&&V.morphTexture!==null||ge.envMap!==Se||B.fog===!0&&ge.fog!==fe||ge.numClippingPlanes!==void 0&&(ge.numClippingPlanes!==Te.numPlanes||ge.numIntersection!==Te.numIntersection)||ge.vertexAlphas!==Ne||ge.vertexTangents!==Oe||ge.morphTargets!==be||ge.morphNormals!==Ze||ge.morphColors!==lt||ge.toneMapping!==rt||ge.morphTargetsCount!==At||!!ge.lightProbeGrid!=b.state.lightProbeGridArray.length>0)&&(Ge=!0):(Ge=!0,ge.__version=B.version);let Wt=ge.currentProgram;Ge===!0&&(Wt=Cs(B,D,V),F&&B.isNodeMaterial&&F.onUpdateProgram(B,Wt,ge));let an=!1,wn=!1,hi=!1,Ke=Wt.getUniforms(),ct=ge.uniforms;if(p.useProgram(Wt.program)&&(an=!0,wn=!0,hi=!0),B.id!==Q&&(Q=B.id,wn=!0),ge.needsLights){let je=Kl(b.state.lightProbeGridArray,V);ge.lightProbeGrid!==je&&(ge.lightProbeGrid=je,wn=!0)}if(an||te!==v){p.buffers.depth.getReversed()&&v.reversedDepth!==!0&&(v._reversedDepth=!0,v.updateProjectionMatrix()),Ke.setValue(L,"projectionMatrix",v.projectionMatrix),Ke.setValue(L,"viewMatrix",v.matrixWorldInverse);let Rn=Ke.map.cameraPosition;Rn!==void 0&&Rn.setValue(L,mt.setFromMatrixPosition(v.matrixWorld)),S.logarithmicDepthBuffer&&Ke.setValue(L,"logDepthBufFC",2/(Math.log(v.far+1)/Math.LN2)),(B.isMeshPhongMaterial||B.isMeshToonMaterial||B.isMeshLambertMaterial||B.isMeshBasicMaterial||B.isMeshStandardMaterial||B.isShaderMaterial)&&Ke.setValue(L,"isOrthographic",v.isOrthographicCamera===!0),te!==v&&(te=v,wn=!0,hi=!0)}if(ge.needsLights&&(Bt.state.directionalShadowMap.length>0&&Ke.setValue(L,"directionalShadowMap",Bt.state.directionalShadowMap,W),Bt.state.spotShadowMap.length>0&&Ke.setValue(L,"spotShadowMap",Bt.state.spotShadowMap,W),Bt.state.pointShadowMap.length>0&&Ke.setValue(L,"pointShadowMap",Bt.state.pointShadowMap,W)),V.isSkinnedMesh){Ke.setOptional(L,V,"bindMatrix"),Ke.setOptional(L,V,"bindMatrixInverse");let je=V.skeleton;je&&(je.boneTexture===null&&je.computeBoneTexture(),Ke.setValue(L,"boneTexture",je.boneTexture,W))}V.isBatchedMesh&&(Ke.setOptional(L,V,"batchingTexture"),Ke.setValue(L,"batchingTexture",V._matricesTexture,W),Ke.setOptional(L,V,"batchingIdTexture"),Ke.setValue(L,"batchingIdTexture",V._indirectTexture,W),Ke.setOptional(L,V,"batchingColorTexture"),V._colorsTexture!==null&&Ke.setValue(L,"batchingColorTexture",V._colorsTexture,W));let Cn=G.morphAttributes;if((Cn.position!==void 0||Cn.normal!==void 0||Cn.color!==void 0)&&P.update(V,G,Wt),(wn||ge.receiveShadow!==V.receiveShadow)&&(ge.receiveShadow=V.receiveShadow,Ke.setValue(L,"receiveShadow",V.receiveShadow)),(B.isMeshStandardMaterial||B.isMeshLambertMaterial||B.isMeshPhongMaterial)&&B.envMap===null&&D.environment!==null&&(ct.envMapIntensity.value=D.environmentIntensity),ct.dfgLUT!==void 0&&(ct.dfgLUT.value=bp()),wn){if(Ke.setValue(L,"toneMappingExposure",I.toneMappingExposure),ge.needsLights&&jl(ct,hi),fe&&B.fog===!0&&Me.refreshFogUniforms(ct,fe),Me.refreshMaterialUniforms(ct,B,ee,se,b.state.transmissionRenderTarget[v.id]),ge.needsLights&&ge.lightProbeGrid){let je=ge.lightProbeGrid;ct.probesSH.value=je.texture,ct.probesMin.value.copy(je.boundingBox.min),ct.probesMax.value.copy(je.boundingBox.max),ct.probesResolution.value.copy(je.resolution)}Ui.upload(L,ho(ge),ct,W)}if(B.isShaderMaterial&&B.uniformsNeedUpdate===!0&&(Ui.upload(L,ho(ge),ct,W),B.uniformsNeedUpdate=!1),B.isSpriteMaterial&&Ke.setValue(L,"center",V.center),Ke.setValue(L,"modelViewMatrix",V.modelViewMatrix),Ke.setValue(L,"normalMatrix",V.normalMatrix),Ke.setValue(L,"modelMatrix",V.matrixWorld),B.uniformsGroups!==void 0){let je=B.uniformsGroups;for(let Rn=0,ui=je.length;Rn<ui;Rn++){let fo=je[Rn];j.update(fo,Wt),j.bind(fo,Wt)}}return Wt}function jl(v,D){v.ambientLightColor.needsUpdate=D,v.lightProbe.needsUpdate=D,v.directionalLights.needsUpdate=D,v.directionalLightShadows.needsUpdate=D,v.pointLights.needsUpdate=D,v.pointLightShadows.needsUpdate=D,v.spotLights.needsUpdate=D,v.spotLightShadows.needsUpdate=D,v.rectAreaLights.needsUpdate=D,v.hemisphereLights.needsUpdate=D}function ec(v){return v.isMeshLambertMaterial||v.isMeshToonMaterial||v.isMeshPhongMaterial||v.isMeshStandardMaterial||v.isShadowMaterial||v.isShaderMaterial&&v.lights===!0}this.getActiveCubeFace=function(){return X},this.getActiveMipmapLevel=function(){return H},this.getRenderTarget=function(){return O},this.setRenderTargetTextures=function(v,D,G){let B=k.get(v);B.__autoAllocateDepthBuffer=v.resolveDepthBuffer===!1,B.__autoAllocateDepthBuffer===!1&&(B.__useRenderToTexture=!1),k.get(v.texture).__webglTexture=D,k.get(v.depthTexture).__webglTexture=B.__autoAllocateDepthBuffer?void 0:G,B.__hasExternalTextures=!0},this.setRenderTargetFramebuffer=function(v,D){let G=k.get(v);G.__webglFramebuffer=D,G.__useDefaultFramebuffer=D===void 0},this.setRenderTarget=function(v,D=0,G=0){O=v,X=D,H=G;let B=null,V=!1,fe=!1;if(v){let ue=k.get(v);if(ue.__useDefaultFramebuffer!==void 0){p.bindFramebuffer(L.FRAMEBUFFER,ue.__webglFramebuffer),de.copy(v.viewport),me.copy(v.scissor),He=v.scissorTest,p.viewport(de),p.scissor(me),p.setScissorTest(He),Q=-1;return}else if(ue.__webglFramebuffer===void 0)W.setupRenderTarget(v);else if(ue.__hasExternalTextures)W.rebindTextures(v,k.get(v.texture).__webglTexture,k.get(v.depthTexture).__webglTexture);else if(v.depthBuffer){let Ne=v.depthTexture;if(ue.__boundDepthTexture!==Ne){if(Ne!==null&&k.has(Ne)&&(v.width!==Ne.image.width||v.height!==Ne.image.height))throw new Error("THREE.WebGLRenderer: Attached DepthTexture is initialized to the incorrect size.");W.setupDepthRenderbuffer(v)}}let ve=v.texture;(ve.isData3DTexture||ve.isDataArrayTexture||ve.isCompressedArrayTexture)&&(fe=!0);let Se=k.get(v).__webglFramebuffer;v.isWebGLCubeRenderTarget?(Array.isArray(Se[D])?B=Se[D][G]:B=Se[D],V=!0):v.samples>0&&W.useMultisampledRTT(v)===!1?B=k.get(v).__webglMultisampledFramebuffer:Array.isArray(Se)?B=Se[G]:B=Se,de.copy(v.viewport),me.copy(v.scissor),He=v.scissorTest}else de.copy(Ee).multiplyScalar(ee).floor(),me.copy(ot).multiplyScalar(ee).floor(),He=Be;if(G!==0&&(B=Y),p.bindFramebuffer(L.FRAMEBUFFER,B)&&p.drawBuffers(v,B),p.viewport(de),p.scissor(me),p.setScissorTest(He),V){let ue=k.get(v.texture);L.framebufferTexture2D(L.FRAMEBUFFER,L.COLOR_ATTACHMENT0,L.TEXTURE_CUBE_MAP_POSITIVE_X+D,ue.__webglTexture,G)}else if(fe){let ue=D;for(let ve=0;ve<v.textures.length;ve++){let Se=k.get(v.textures[ve]);L.framebufferTextureLayer(L.FRAMEBUFFER,L.COLOR_ATTACHMENT0+ve,Se.__webglTexture,G,ue)}}else if(v!==null&&G!==0){let ue=k.get(v.texture);L.framebufferTexture2D(L.FRAMEBUFFER,L.COLOR_ATTACHMENT0,L.TEXTURE_2D,ue.__webglTexture,G)}Q=-1},this.readRenderTargetPixels=function(v,D,G,B,V,fe,_e,ue=0){if(!(v&&v.isWebGLRenderTarget)){Ce("WebGLRenderer.readRenderTargetPixels: renderTarget is not THREE.WebGLRenderTarget.");return}let ve=k.get(v).__webglFramebuffer;if(v.isWebGLCubeRenderTarget&&_e!==void 0&&(ve=ve[_e]),ve){p.bindFramebuffer(L.FRAMEBUFFER,ve);try{let Se=v.textures[ue],Ne=Se.format,Oe=Se.type;if(v.textures.length>1&&L.readBuffer(L.COLOR_ATTACHMENT0+ue),!S.textureFormatReadable(Ne)){Ce("WebGLRenderer.readRenderTargetPixels: renderTarget is not in RGBA or implementation defined format.");return}if(!S.textureTypeReadable(Oe)){Ce("WebGLRenderer.readRenderTargetPixels: renderTarget is not in UnsignedByteType or implementation defined type.");return}D>=0&&D<=v.width-B&&G>=0&&G<=v.height-V&&L.readPixels(D,G,B,V,le.convert(Ne),le.convert(Oe),fe)}finally{let Se=O!==null?k.get(O).__webglFramebuffer:null;p.bindFramebuffer(L.FRAMEBUFFER,Se)}}},this.readRenderTargetPixelsAsync=async function(v,D,G,B,V,fe,_e,ue=0){if(!(v&&v.isWebGLRenderTarget))throw new Error("THREE.WebGLRenderer.readRenderTargetPixels: renderTarget is not THREE.WebGLRenderTarget.");let ve=k.get(v).__webglFramebuffer;if(v.isWebGLCubeRenderTarget&&_e!==void 0&&(ve=ve[_e]),ve)if(D>=0&&D<=v.width-B&&G>=0&&G<=v.height-V){p.bindFramebuffer(L.FRAMEBUFFER,ve);let Se=v.textures[ue],Ne=Se.format,Oe=Se.type;if(v.textures.length>1&&L.readBuffer(L.COLOR_ATTACHMENT0+ue),!S.textureFormatReadable(Ne))throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: renderTarget is not in RGBA or implementation defined format.");if(!S.textureTypeReadable(Oe))throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: renderTarget is not in UnsignedByteType or implementation defined type.");let be=L.createBuffer();L.bindBuffer(L.PIXEL_PACK_BUFFER,be),L.bufferData(L.PIXEL_PACK_BUFFER,fe.byteLength,L.STREAM_READ),L.readPixels(D,G,B,V,le.convert(Ne),le.convert(Oe),0);let Ze=O!==null?k.get(O).__webglFramebuffer:null;p.bindFramebuffer(L.FRAMEBUFFER,Ze);let lt=L.fenceSync(L.SYNC_GPU_COMMANDS_COMPLETE,0);return L.flush(),await pl(L,lt,4),L.bindBuffer(L.PIXEL_PACK_BUFFER,be),L.getBufferSubData(L.PIXEL_PACK_BUFFER,0,fe),L.deleteBuffer(be),L.deleteSync(lt),fe}else throw new Error("THREE.WebGLRenderer.readRenderTargetPixelsAsync: requested read bounds are out of range.")},this.copyFramebufferToTexture=function(v,D=null,G=0){let B=Math.pow(2,-G),V=Math.floor(v.image.width*B),fe=Math.floor(v.image.height*B),_e=D!==null?D.x:0,ue=D!==null?D.y:0;W.setTexture2D(v,0),L.copyTexSubImage2D(L.TEXTURE_2D,G,0,0,_e,ue,V,fe),p.unbindTexture()},this.copyTextureToTexture=function(v,D,G=null,B=null,V=0,fe=0){let _e,ue,ve,Se,Ne,Oe,be,Ze,lt,rt=v.isCompressedTexture?v.mipmaps[fe]:v.image;if(G!==null)_e=G.max.x-G.min.x,ue=G.max.y-G.min.y,ve=G.isBox3?G.max.z-G.min.z:1,Se=G.min.x,Ne=G.min.y,Oe=G.isBox3?G.min.z:0;else{let ct=Math.pow(2,-V);_e=Math.floor(rt.width*ct),ue=Math.floor(rt.height*ct),v.isDataArrayTexture?ve=rt.depth:v.isData3DTexture?ve=Math.floor(rt.depth*ct):ve=1,Se=0,Ne=0,Oe=0}B!==null?(be=B.x,Ze=B.y,lt=B.z):(be=0,Ze=0,lt=0);let $e=le.convert(D.format),At=le.convert(D.type),ge;D.isData3DTexture?(W.setTexture3D(D,0),ge=L.TEXTURE_3D):D.isDataArrayTexture||D.isCompressedArrayTexture?(W.setTexture2DArray(D,0),ge=L.TEXTURE_2D_ARRAY):(W.setTexture2D(D,0),ge=L.TEXTURE_2D),p.activeTexture(L.TEXTURE0),p.pixelStorei(L.UNPACK_FLIP_Y_WEBGL,D.flipY),p.pixelStorei(L.UNPACK_PREMULTIPLY_ALPHA_WEBGL,D.premultiplyAlpha),p.pixelStorei(L.UNPACK_ALIGNMENT,D.unpackAlignment);let Bt=p.getParameter(L.UNPACK_ROW_LENGTH),Ge=p.getParameter(L.UNPACK_IMAGE_HEIGHT),Wt=p.getParameter(L.UNPACK_SKIP_PIXELS),an=p.getParameter(L.UNPACK_SKIP_ROWS),wn=p.getParameter(L.UNPACK_SKIP_IMAGES);p.pixelStorei(L.UNPACK_ROW_LENGTH,rt.width),p.pixelStorei(L.UNPACK_IMAGE_HEIGHT,rt.height),p.pixelStorei(L.UNPACK_SKIP_PIXELS,Se),p.pixelStorei(L.UNPACK_SKIP_ROWS,Ne),p.pixelStorei(L.UNPACK_SKIP_IMAGES,Oe);let hi=v.isDataArrayTexture||v.isData3DTexture,Ke=D.isDataArrayTexture||D.isData3DTexture;if(v.isDepthTexture){let ct=k.get(v),Cn=k.get(D),je=k.get(ct.__renderTarget),Rn=k.get(Cn.__renderTarget);p.bindFramebuffer(L.READ_FRAMEBUFFER,je.__webglFramebuffer),p.bindFramebuffer(L.DRAW_FRAMEBUFFER,Rn.__webglFramebuffer);for(let ui=0;ui<ve;ui++)hi&&(L.framebufferTextureLayer(L.READ_FRAMEBUFFER,L.COLOR_ATTACHMENT0,k.get(v).__webglTexture,V,Oe+ui),L.framebufferTextureLayer(L.DRAW_FRAMEBUFFER,L.COLOR_ATTACHMENT0,k.get(D).__webglTexture,fe,lt+ui)),L.blitFramebuffer(Se,Ne,_e,ue,be,Ze,_e,ue,L.DEPTH_BUFFER_BIT,L.NEAREST);p.bindFramebuffer(L.READ_FRAMEBUFFER,null),p.bindFramebuffer(L.DRAW_FRAMEBUFFER,null)}else if(V!==0||v.isRenderTargetTexture||k.has(v)){let ct=k.get(v),Cn=k.get(D);p.bindFramebuffer(L.READ_FRAMEBUFFER,Z),p.bindFramebuffer(L.DRAW_FRAMEBUFFER,z);for(let je=0;je<ve;je++)hi?L.framebufferTextureLayer(L.READ_FRAMEBUFFER,L.COLOR_ATTACHMENT0,ct.__webglTexture,V,Oe+je):L.framebufferTexture2D(L.READ_FRAMEBUFFER,L.COLOR_ATTACHMENT0,L.TEXTURE_2D,ct.__webglTexture,V),Ke?L.framebufferTextureLayer(L.DRAW_FRAMEBUFFER,L.COLOR_ATTACHMENT0,Cn.__webglTexture,fe,lt+je):L.framebufferTexture2D(L.DRAW_FRAMEBUFFER,L.COLOR_ATTACHMENT0,L.TEXTURE_2D,Cn.__webglTexture,fe),V!==0?L.blitFramebuffer(Se,Ne,_e,ue,be,Ze,_e,ue,L.COLOR_BUFFER_BIT,L.NEAREST):Ke?L.copyTexSubImage3D(ge,fe,be,Ze,lt+je,Se,Ne,_e,ue):L.copyTexSubImage2D(ge,fe,be,Ze,Se,Ne,_e,ue);p.bindFramebuffer(L.READ_FRAMEBUFFER,null),p.bindFramebuffer(L.DRAW_FRAMEBUFFER,null)}else Ke?v.isDataTexture||v.isData3DTexture?L.texSubImage3D(ge,fe,be,Ze,lt,_e,ue,ve,$e,At,rt.data):D.isCompressedArrayTexture?L.compressedTexSubImage3D(ge,fe,be,Ze,lt,_e,ue,ve,$e,rt.data):L.texSubImage3D(ge,fe,be,Ze,lt,_e,ue,ve,$e,At,rt):v.isDataTexture?L.texSubImage2D(L.TEXTURE_2D,fe,be,Ze,_e,ue,$e,At,rt.data):v.isCompressedTexture?L.compressedTexSubImage2D(L.TEXTURE_2D,fe,be,Ze,rt.width,rt.height,$e,rt.data):L.texSubImage2D(L.TEXTURE_2D,fe,be,Ze,_e,ue,$e,At,rt);p.pixelStorei(L.UNPACK_ROW_LENGTH,Bt),p.pixelStorei(L.UNPACK_IMAGE_HEIGHT,Ge),p.pixelStorei(L.UNPACK_SKIP_PIXELS,Wt),p.pixelStorei(L.UNPACK_SKIP_ROWS,an),p.pixelStorei(L.UNPACK_SKIP_IMAGES,wn),fe===0&&D.generateMipmaps&&L.generateMipmap(ge),p.unbindTexture()},this.initRenderTarget=function(v){k.get(v).__webglFramebuffer===void 0&&W.setupRenderTarget(v)},this.initTexture=function(v){v.isCubeTexture?W.setTextureCube(v,0):v.isData3DTexture?W.setTexture3D(v,0):v.isDataArrayTexture||v.isCompressedArrayTexture?W.setTexture2DArray(v,0):W.setTexture2D(v,0),p.unbindTexture()},this.resetState=function(){X=0,H=0,O=null,p.reset(),pe.reset()},typeof __THREE_DEVTOOLS__<"u"&&__THREE_DEVTOOLS__.dispatchEvent(new CustomEvent("observe",{detail:this}))}get coordinateSystem(){return Qt}get outputColorSpace(){return this._outputColorSpace}set outputColorSpace(e){this._outputColorSpace=e;let t=this.getContext();t.drawingBufferColorSpace=ze._getDrawingBufferColorSpace(e),t.unpackColorSpace=ze._getUnpackColorSpace()}};var Fi={name:"CopyShader",uniforms:{tDiffuse:{value:null},opacity:{value:1}},vertexShader:`

		varying vec2 vUv;

		void main() {

			vUv = uv;
			gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );

		}`,fragmentShader:`

		uniform float opacity;

		uniform sampler2D tDiffuse;

		varying vec2 vUv;

		void main() {

			vec4 texel = texture2D( tDiffuse, vUv );
			gl_FragColor = opacity * texel;


		}`};var nn=class{constructor(){this.isPass=!0,this.enabled=!0,this.needsSwap=!0,this.clear=!1,this.renderToScreen=!1}setSize(){}render(){console.error("THREE.Pass: .render() must be implemented in derived pass.")}dispose(){}},Ep=new si(-1,1,1,-1,0,1),no=class extends Tt{constructor(){super(),this.setAttribute("position",new ht([-1,3,0,-1,-1,0,3,-1,0],3)),this.setAttribute("uv",new ht([0,2,0,0,2,0],2))}},Ap=new no,Oi=class{constructor(e){this._mesh=new Et(Ap,e)}dispose(){this._mesh.geometry.dispose()}render(e){e.render(this._mesh,Ep)}get material(){return this._mesh.material}set material(e){this._mesh.material=e}};var A0=class extends nn{constructor(e,t="tDiffuse"){super(),this.textureID=t,this.uniforms=null,this.material=null,e instanceof ut?(this.uniforms=e.uniforms,this.material=e):e&&(this.uniforms=oi.clone(e.uniforms),this.material=new ut({name:e.name!==void 0?e.name:"unspecified",defines:Object.assign({},e.defines),uniforms:this.uniforms,vertexShader:e.vertexShader,fragmentShader:e.fragmentShader})),this._fsQuad=new Oi(this.material)}render(e,t,n){this.uniforms[this.textureID]&&(this.uniforms[this.textureID].value=n.texture),this._fsQuad.material=this.material,this.renderToScreen?(e.setRenderTarget(null),this._fsQuad.render(e)):(e.setRenderTarget(t),this.clear&&e.clear(e.autoClearColor,e.autoClearDepth,e.autoClearStencil),this._fsQuad.render(e))}dispose(){this.material.dispose(),this._fsQuad.dispose()}};var As=class extends nn{constructor(e,t){super(),this.scene=e,this.camera=t,this.clear=!0,this.needsSwap=!1,this.inverse=!1}render(e,t,n){let s=e.getContext(),r=e.state;r.buffers.color.setMask(!1),r.buffers.depth.setMask(!1),r.buffers.color.setLocked(!0),r.buffers.depth.setLocked(!0);let a,o;this.inverse?(a=0,o=1):(a=1,o=0),r.buffers.stencil.setTest(!0),r.buffers.stencil.setOp(s.REPLACE,s.REPLACE,s.REPLACE),r.buffers.stencil.setFunc(s.ALWAYS,a,4294967295),r.buffers.stencil.setClear(o),r.buffers.stencil.setLocked(!0),e.setRenderTarget(n),this.clear&&e.clear(),e.render(this.scene,this.camera),e.setRenderTarget(t),this.clear&&e.clear(),e.render(this.scene,this.camera),r.buffers.color.setLocked(!1),r.buffers.depth.setLocked(!1),r.buffers.color.setMask(!0),r.buffers.depth.setMask(!0),r.buffers.stencil.setLocked(!1),r.buffers.stencil.setFunc(s.EQUAL,1,4294967295),r.buffers.stencil.setOp(s.KEEP,s.KEEP,s.KEEP),r.buffers.stencil.setLocked(!0)}},w0=class extends nn{constructor(){super(),this.needsSwap=!1}render(e){e.state.buffers.stencil.setLocked(!1),e.state.buffers.stencil.setTest(!1)}};var C0=class{constructor(e,t){if(this.renderer=e,this._pixelRatio=e.getPixelRatio(),t===void 0){let n=e.getSize(new Re);this._width=n.width,this._height=n.height,t=new gt(this._width*this._pixelRatio,this._height*this._pixelRatio,{type:It}),t.texture.name="EffectComposer.rt1"}else this._width=t.width,this._height=t.height;this.renderTarget1=t,this.renderTarget2=t.clone(),this.renderTarget2.texture.name="EffectComposer.rt2",this.writeBuffer=this.renderTarget1,this.readBuffer=this.renderTarget2,this.renderToScreen=!0,this.passes=[],this.copyPass=new A0(Fi),this.copyPass.material.blending=Yt,this.timer=new us}swapBuffers(){let e=this.readBuffer;this.readBuffer=this.writeBuffer,this.writeBuffer=e}addPass(e){this.passes.push(e),e.setSize(this._width*this._pixelRatio,this._height*this._pixelRatio)}insertPass(e,t){this.passes.splice(t,0,e),e.setSize(this._width*this._pixelRatio,this._height*this._pixelRatio)}removePass(e){let t=this.passes.indexOf(e);t!==-1&&this.passes.splice(t,1)}isLastEnabledPass(e){for(let t=e+1;t<this.passes.length;t++)if(this.passes[t].enabled)return!1;return!0}render(e){this.timer.update(),e===void 0&&(e=this.timer.getDelta());let t=this.renderer.getRenderTarget(),n=!1;for(let s=0,r=this.passes.length;s<r;s++){let a=this.passes[s];if(a.enabled!==!1){if(a.renderToScreen=this.renderToScreen&&this.isLastEnabledPass(s),a.render(this.renderer,this.writeBuffer,this.readBuffer,e,n),a.needsSwap){if(n){let o=this.renderer.getContext(),c=this.renderer.state.buffers.stencil;c.setFunc(o.NOTEQUAL,1,4294967295),this.copyPass.render(this.renderer,this.writeBuffer,this.readBuffer,e),c.setFunc(o.EQUAL,1,4294967295)}this.swapBuffers()}As!==void 0&&(a instanceof As?n=!0:a instanceof w0&&(n=!1))}}this.renderer.setRenderTarget(t)}reset(e){if(e===void 0){let t=this.renderer.getSize(new Re);this._pixelRatio=this.renderer.getPixelRatio(),this._width=t.width,this._height=t.height,e=this.renderTarget1.clone(),e.setSize(this._width*this._pixelRatio,this._height*this._pixelRatio)}this.renderTarget1.dispose(),this.renderTarget2.dispose(),this.renderTarget1=e,this.renderTarget2=e.clone(),this.writeBuffer=this.renderTarget1,this.readBuffer=this.renderTarget2}setSize(e,t){this._width=e,this._height=t;let n=this._width*this._pixelRatio,s=this._height*this._pixelRatio;this.renderTarget1.setSize(n,s),this.renderTarget2.setSize(n,s);for(let r=0;r<this.passes.length;r++)this.passes[r].setSize(n,s)}setPixelRatio(e){this._pixelRatio=e,this.setSize(this._width,this._height)}dispose(){this.renderTarget1.dispose(),this.renderTarget2.dispose(),this.copyPass.dispose()}};var R0=class extends nn{constructor(e,t,n=null,s=null,r=null){super(),this.scene=e,this.camera=t,this.overrideMaterial=n,this.clearColor=s,this.clearAlpha=r,this.clear=!0,this.clearDepth=!1,this.needsSwap=!1,this.isRenderPass=!0,this._oldClearColor=new Le}render(e,t,n){let s=e.autoClear;e.autoClear=!1;let r,a;this.overrideMaterial!==null&&(a=this.scene.overrideMaterial,this.scene.overrideMaterial=this.overrideMaterial),this.clearColor!==null&&(e.getClearColor(this._oldClearColor),e.setClearColor(this.clearColor,e.getClearAlpha())),this.clearAlpha!==null&&(r=e.getClearAlpha(),e.setClearAlpha(this.clearAlpha)),this.clearDepth==!0&&e.clearDepth(),e.setRenderTarget(this.renderToScreen?null:n),this.clear===!0&&e.clear(e.autoClearColor,e.autoClearDepth,e.autoClearStencil),e.render(this.scene,this.camera),this.clearColor!==null&&e.setClearColor(this._oldClearColor),this.clearAlpha!==null&&e.setClearAlpha(r),this.overrideMaterial!==null&&(this.scene.overrideMaterial=a),e.autoClear=s}};var Yl={name:"LuminosityHighPassShader",uniforms:{tDiffuse:{value:null},luminosityThreshold:{value:1},smoothWidth:{value:1},defaultColor:{value:new Le(0)},defaultOpacity:{value:0}},vertexShader:`

		varying vec2 vUv;

		void main() {

			vUv = uv;

			gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );

		}`,fragmentShader:`

		uniform sampler2D tDiffuse;
		uniform vec3 defaultColor;
		uniform float defaultOpacity;
		uniform float luminosityThreshold;
		uniform float smoothWidth;

		varying vec2 vUv;

		void main() {

			vec4 texel = texture2D( tDiffuse, vUv );

			float v = luminance( texel.xyz );

			vec4 outputColor = vec4( defaultColor.rgb, defaultOpacity );

			float alpha = smoothstep( luminosityThreshold, luminosityThreshold + smoothWidth, v );

			gl_FragColor = mix( outputColor, texel, alpha );

		}`};var Bi=class i extends nn{constructor(e,t=1,n,s){super(),this.strength=t,this.radius=n,this.threshold=s,this.resolution=e!==void 0?new Re(e.x,e.y):new Re(256,256),this.clearColor=new Le(0,0,0),this.needsSwap=!1,this.renderTargetsHorizontal=[],this.renderTargetsVertical=[],this.nMips=5;let r=Math.round(this.resolution.x/2),a=Math.round(this.resolution.y/2);this.renderTargetBright=new gt(r,a,{type:It}),this.renderTargetBright.texture.name="UnrealBloomPass.bright",this.renderTargetBright.texture.generateMipmaps=!1;for(let u=0;u<this.nMips;u++){let f=new gt(r,a,{type:It});f.texture.name="UnrealBloomPass.h"+u,f.texture.generateMipmaps=!1,this.renderTargetsHorizontal.push(f);let h=new gt(r,a,{type:It});h.texture.name="UnrealBloomPass.v"+u,h.texture.generateMipmaps=!1,this.renderTargetsVertical.push(h),r=Math.round(r/2),a=Math.round(a/2)}let o=Yl;this.highPassUniforms=oi.clone(o.uniforms),this.highPassUniforms.luminosityThreshold.value=s,this.highPassUniforms.smoothWidth.value=.01,this.materialHighPassFilter=new ut({uniforms:this.highPassUniforms,vertexShader:o.vertexShader,fragmentShader:o.fragmentShader}),this.separableBlurMaterials=[];let c=[6,10,14,18,22];r=Math.round(this.resolution.x/2),a=Math.round(this.resolution.y/2);for(let u=0;u<this.nMips;u++)this.separableBlurMaterials.push(this._getSeparableBlurMaterial(c[u])),this.separableBlurMaterials[u].uniforms.invSize.value=new Re(1/r,1/a),r=Math.round(r/2),a=Math.round(a/2);this.compositeMaterial=this._getCompositeMaterial(this.nMips),this.compositeMaterial.uniforms.blurTexture1.value=this.renderTargetsVertical[0].texture,this.compositeMaterial.uniforms.blurTexture2.value=this.renderTargetsVertical[1].texture,this.compositeMaterial.uniforms.blurTexture3.value=this.renderTargetsVertical[2].texture,this.compositeMaterial.uniforms.blurTexture4.value=this.renderTargetsVertical[3].texture,this.compositeMaterial.uniforms.blurTexture5.value=this.renderTargetsVertical[4].texture,this.compositeMaterial.uniforms.bloomStrength.value=t,this.compositeMaterial.uniforms.bloomRadius.value=.1;let l=[1,.8,.6,.4,.2];this.compositeMaterial.uniforms.bloomFactors.value=l,this.bloomTintColors=[new N(1,1,1),new N(1,1,1),new N(1,1,1),new N(1,1,1),new N(1,1,1)],this.compositeMaterial.uniforms.bloomTintColors.value=this.bloomTintColors,this.copyUniforms=oi.clone(Fi.uniforms),this.blendMaterial=new ut({uniforms:this.copyUniforms,vertexShader:Fi.vertexShader,fragmentShader:Fi.fragmentShader,premultipliedAlpha:!0,blending:fs,depthTest:!1,depthWrite:!1,transparent:!0}),this._oldClearColor=new Le,this._oldClearAlpha=1,this._basic=new pn,this._fsQuad=new Oi(null)}dispose(){for(let e=0;e<this.renderTargetsHorizontal.length;e++)this.renderTargetsHorizontal[e].dispose();for(let e=0;e<this.renderTargetsVertical.length;e++)this.renderTargetsVertical[e].dispose();this.renderTargetBright.dispose();for(let e=0;e<this.separableBlurMaterials.length;e++)this.separableBlurMaterials[e].dispose();this.compositeMaterial.dispose(),this.blendMaterial.dispose(),this._basic.dispose(),this._fsQuad.dispose()}setSize(e,t){let n=Math.round(e/2),s=Math.round(t/2);this.renderTargetBright.setSize(n,s);for(let r=0;r<this.nMips;r++)this.renderTargetsHorizontal[r].setSize(n,s),this.renderTargetsVertical[r].setSize(n,s),this.separableBlurMaterials[r].uniforms.invSize.value=new Re(1/n,1/s),n=Math.round(n/2),s=Math.round(s/2)}render(e,t,n,s,r){e.getClearColor(this._oldClearColor),this._oldClearAlpha=e.getClearAlpha();let a=e.autoClear;e.autoClear=!1,e.setClearColor(this.clearColor,0),r&&e.state.buffers.stencil.setTest(!1),this.renderToScreen&&(this._fsQuad.material=this._basic,this._basic.map=n.texture,e.setRenderTarget(null),e.clear(),this._fsQuad.render(e)),this.highPassUniforms.tDiffuse.value=n.texture,this.highPassUniforms.luminosityThreshold.value=this.threshold,this._fsQuad.material=this.materialHighPassFilter,e.setRenderTarget(this.renderTargetBright),e.clear(),this._fsQuad.render(e);let o=this.renderTargetBright;for(let c=0;c<this.nMips;c++)this._fsQuad.material=this.separableBlurMaterials[c],this.separableBlurMaterials[c].uniforms.colorTexture.value=o.texture,this.separableBlurMaterials[c].uniforms.direction.value=i.BlurDirectionX,e.setRenderTarget(this.renderTargetsHorizontal[c]),e.clear(),this._fsQuad.render(e),this.separableBlurMaterials[c].uniforms.colorTexture.value=this.renderTargetsHorizontal[c].texture,this.separableBlurMaterials[c].uniforms.direction.value=i.BlurDirectionY,e.setRenderTarget(this.renderTargetsVertical[c]),e.clear(),this._fsQuad.render(e),o=this.renderTargetsVertical[c];this._fsQuad.material=this.compositeMaterial,this.compositeMaterial.uniforms.bloomStrength.value=this.strength,this.compositeMaterial.uniforms.bloomRadius.value=this.radius,this.compositeMaterial.uniforms.bloomTintColors.value=this.bloomTintColors,e.setRenderTarget(this.renderTargetsHorizontal[0]),e.clear(),this._fsQuad.render(e),this._fsQuad.material=this.blendMaterial,this.copyUniforms.tDiffuse.value=this.renderTargetsHorizontal[0].texture,r&&e.state.buffers.stencil.setTest(!0),this.renderToScreen?(e.setRenderTarget(null),this._fsQuad.render(e)):(e.setRenderTarget(n),this._fsQuad.render(e)),e.setClearColor(this._oldClearColor,this._oldClearAlpha),e.autoClear=a}_getSeparableBlurMaterial(e){let t=[],n=e/3;for(let s=0;s<e;s++)t.push(.39894*Math.exp(-.5*s*s/(n*n))/n);return new ut({defines:{KERNEL_RADIUS:e},uniforms:{colorTexture:{value:null},invSize:{value:new Re(.5,.5)},direction:{value:new Re(.5,.5)},gaussianCoefficients:{value:t}},vertexShader:`

				varying vec2 vUv;

				void main() {

					vUv = uv;
					gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );

				}`,fragmentShader:`

				#include <common>

				varying vec2 vUv;

				uniform sampler2D colorTexture;
				uniform vec2 invSize;
				uniform vec2 direction;
				uniform float gaussianCoefficients[KERNEL_RADIUS];

				void main() {

					float weightSum = gaussianCoefficients[0];
					vec3 diffuseSum = texture2D( colorTexture, vUv ).rgb * weightSum;

					for ( int i = 1; i < KERNEL_RADIUS; i ++ ) {

						float x = float( i );
						float w = gaussianCoefficients[i];
						vec2 uvOffset = direction * invSize * x;
						vec3 sample1 = texture2D( colorTexture, vUv + uvOffset ).rgb;
						vec3 sample2 = texture2D( colorTexture, vUv - uvOffset ).rgb;
						diffuseSum += ( sample1 + sample2 ) * w;

					}

					gl_FragColor = vec4( diffuseSum, 1.0 );

				}`})}_getCompositeMaterial(e){return new ut({defines:{NUM_MIPS:e},uniforms:{blurTexture1:{value:null},blurTexture2:{value:null},blurTexture3:{value:null},blurTexture4:{value:null},blurTexture5:{value:null},bloomStrength:{value:1},bloomFactors:{value:null},bloomTintColors:{value:null},bloomRadius:{value:0}},vertexShader:`

				varying vec2 vUv;

				void main() {

					vUv = uv;
					gl_Position = projectionMatrix * modelViewMatrix * vec4( position, 1.0 );

				}`,fragmentShader:`

				varying vec2 vUv;

				uniform sampler2D blurTexture1;
				uniform sampler2D blurTexture2;
				uniform sampler2D blurTexture3;
				uniform sampler2D blurTexture4;
				uniform sampler2D blurTexture5;
				uniform float bloomStrength;
				uniform float bloomRadius;
				uniform float bloomFactors[NUM_MIPS];
				uniform vec3 bloomTintColors[NUM_MIPS];

				float lerpBloomFactor( const in float factor ) {

					float mirrorFactor = 1.2 - factor;
					return mix( factor, mirrorFactor, bloomRadius );

				}

				void main() {

					// 3.0 for backwards compatibility with previous alpha-based intensity
					vec3 bloom = 3.0 * bloomStrength * (
						lerpBloomFactor( bloomFactors[ 0 ] ) * bloomTintColors[ 0 ] * texture2D( blurTexture1, vUv ).rgb +
						lerpBloomFactor( bloomFactors[ 1 ] ) * bloomTintColors[ 1 ] * texture2D( blurTexture2, vUv ).rgb +
						lerpBloomFactor( bloomFactors[ 2 ] ) * bloomTintColors[ 2 ] * texture2D( blurTexture3, vUv ).rgb +
						lerpBloomFactor( bloomFactors[ 3 ] ) * bloomTintColors[ 3 ] * texture2D( blurTexture4, vUv ).rgb +
						lerpBloomFactor( bloomFactors[ 4 ] ) * bloomTintColors[ 4 ] * texture2D( blurTexture5, vUv ).rgb
					);

					float bloomAlpha = max( bloom.r, max( bloom.g, bloom.b ) );
					gl_FragColor = vec4( bloom, bloomAlpha );

				}`})}};Bi.BlurDirectionX=new Re(1,0);Bi.BlurDirectionY=new Re(0,1);var ci=Float32Array.from([.032,.993,-.114,.108,.991,-.073,.053,.991,-.123,.095,.99,-.101,.027,.99,-.14,.129,.99,-.065,.076,.989,-.126,.118,.988,-.096,.049,.988,-.147,.148,.988,-.051,.1,.987,-.125,.017,.987,-.161,.14,.986,-.085,.074,.986,-.15,.124,.985,-.118,-.011,.985,.171,.041,.985,-.169,.16,.985,-.07,.099,.984,-.148,.004,.984,-.18,.147,.983,-.107,.176,.983,.052,.125,.982,-.141,.03,.982,-.188,.169,.981,-.091,.094,.981,-.169,.15,.98,-.129,.195,.98,.04,.122,.979,-.163,.016,.979,-.205,.173,.978,-.113,.086,.978,-.19,.149,.977,-.152,.195,.976,-.093,.116,.976,-.185,-.002,.976,-.22,.174,.975,-.136,.075,.975,-.21,.145,.974,-.174,.029,.974,-.226,.198,.973,-.115,.106,.973,-.205,-.021,.972,-.232,.172,.972,-.159,.219,.971,-.091,.137,.971,-.196,.198,.97,-.139,-.053,.97,.237,-.121,.97,-.21,-.042,.969,-.242,.167,.969,-.181,.222,.968,-.114,-.086,.968,.235,-.095,.968,-.232,-.01,.967,-.253,.196,.967,-.162,-.035,.967,.252,.159,.966,-.204,-.193,.966,.174,.025,.966,-.259,.221,.965,-.139,-.07,.965,.252,.19,.964,-.186,-.014,.964,.266,.244,.963,-.111,-.106,.963,.247,.218,.962,-.163,-.051,.962,.268,-.144,.962,-.232,.181,.961,-.209,.008,.961,.277,.156,.96,.231,.244,.96,-.136,-.02,.959,-.281,.212,.959,-.188,-.03,.959,.282,-.126,.958,.257,.169,.958,-.232,.032,.958,.286,.018,.957,-.288,.24,.957,-.161,-.068,.957,.282,-.14,.957,-.254,-.162,.956,.243,-.045,.956,-.289,.203,.956,-.212,-.006,.956,.294,.265,.955,-.13,-.108,.955,.276,.234,.954,-.187,-.047,.954,.296,-.166,.954,-.25,-.146,.953,.264,.191,.953,-.236,.018,.953,.303,.035,.952,-.303,.179,.952,.247,.262,.952,-.157,-.087,.952,.293,-.134,.952,-.275,.225,.951,-.212,-.023,.951,.309,-.259,.951,.17,.076,.951,-.301,.286,.95,-.123,-.128,.95,.284,-.098,.95,-.296,.045,.95,.31,.01,.949,-.314,.256,.949,-.184,-.065,.949,.309,-.161,.949,-.272,.111,.949,.296,-.168,.948,.269,.213,.948,-.237,.003,.948,.319,-.252,.948,.197,.053,.947,-.316,.283,.947,-.151,-.107,.947,.303,-.125,.947,-.296,-.206,.946,.249,-.324,.946,-.012,.247,.946,-.21,-.04,.946,.322,-.281,.946,.164,.096,.946,-.311,-.149,.945,.29,-.086,.945,-.315,.03,.945,.326,-.241,.944,.223,.027,.944,-.328,.277,.944,-.178,-.084,.944,.319,-.305,.944,.128,.101,.944,.316,-.19,.943,.272,.235,.943,-.236,-.014,.943,.333,-.273,.943,.192,.072,.942,-.327,.304,.942,-.142,-.128,.942,.31,-.115,.942,-.315,.298,.942,.155,.059,.942,.332,-.228,.941,.249,.269,.941,-.206,-.059,.941,.333,-.301,.941,.156,.117,.941,-.319,.13,.94,.314,-.308,.94,-.144,-.171,.94,.295,-.073,.94,-.333,.22,.94,-.261,-.263,.939,.219,.298,.939,-.171,-.105,.939,.328,-.144,.939,-.312,.318,.939,.133,.088,.939,.334,-.29,.938,-.187,-.212,.938,.273,.257,.938,-.233,-.032,.938,.346,-.21,.938,-.277,-.294,.938,.185,.092,.937,-.336,.159,.937,.31,-.327,.937,-.121,-.15,.937,.315,-.103,.937,-.334,.302,.937,.177,-.342,.937,.073,.043,.937,.348,-.267,.937,-.227,-.25,.936,.246,.29,.936,-.2,-.079,.936,.343,.335,.936,.109,-.321,.936,.146,.118,.935,.333,-.312,.935,-.166,-.193,.935,.297,-.354,.935,.027,.243,.935,-.259,-.004,.935,.355,-.238,.935,-.265,-.285,.934,.214,.318,.934,-.161,-.126,.934,.334,-.133,.934,-.332,.322,.934,.155,-.343,.934,.104,.073,.934,.351,-.291,.933,-.209,-.234,.933,.272,-.011,.933,-.359,.279,.933,-.228,-.052,.933,.357,-.203,.933,-.298,-.315,.933,.176,.113,.932,-.343,.148,.932,.33,-.332,.932,-.143,-.172,.932,.319,.303,.932,.199,-.358,.932,.058,.026,.932,.362,-.264,.932,-.25,-.272,.931,.242,.037,.931,-.362,.217,.931,.293,.311,.931,-.191,-.1,.931,.351,-.164,.931,-.327,.342,.931,.131,-.34,.931,.135,.104,.93,.351,-.314,.93,-.189,-.216,.93,.297,-.368,.93,.01,.265,.93,-.256,-.022,.93,.368,-.232,.93,-.286,-.306,.929,.206,.086,.929,-.359,.179,.929,.323,-.35,.929,-.118,-.148,.929,.339,.325,.929,.177,-.36,.929,.089,.057,.929,.367,-.29,.928,-.232,-.257,.928,.269,.007,.928,-.372,.3,.928,-.221,-.072,.928,.366,-.194,.928,-.319,.359,.928,.104,-.335,.928,.166,.135,.927,-.349,.136,.927,.349,-.336,.927,-.165,-.194,.927,.321,.303,.927,.222,-.373,.927,.041,.248,.927,-.282,.008,.927,.376,-.26,.927,-.272,-.294,.926,.236,.209,.926,.314,-.122,.926,.358,.346,.926,.153,-.359,.926,.121,.089,.925,.368,-.315,.925,-.211,-.238,.925,.295,-.024,.925,-.379,-.38,.925,-.009,.287,.925,-.25,-.043,.925,.378,-.224,.925,-.308,-.327,.924,.197,.168,.924,.343,-.355,.924,-.14,-.171,.924,.342,-.105,.924,-.368,.326,.924,.2,-.376,.924,.073,.228,.924,-.308,.04,.924,.381,-.287,.923,-.254,-.279,.923,.264,.027,.923,-.383,.239,.923,.301,.321,.923,-.212,-.094,.923,.374,-.183,.923,-.339,.364,.923,.126,-.354,.923,.153,.158,.922,-.352,.122,.922,.367,-.338,.922,-.188,-.217,.922,.32,-.056,.922,-.383,.3,.922,.245,-.387,.922,.022,.27,.922,-.278,-.011,.922,.388,-.254,.922,-.294,-.315,.921,.227,.199,.921,.334,-.373,.921,-.112,-.144,.921,.362,-.138,.921,-.365,.348,.921,.176,-.376,.921,.106,.073,.92,.384,-.313,.92,-.234,-.261,.92,.292,-.005,.92,-.392,-.391,.92,-.03,.309,.92,-.242,-.064,.92,.387,-.215,.92,-.329,.381,.92,.098,-.347,.919,.185,.131,.919,-.371,.154,.919,.362,-.359,.919,-.163,-.194,.919,.343,-.089,.919,-.384,.326,.919,.223,-.391,.919,.055,.251,.919,-.305,.021,.919,.395,-.282,.918,-.277,-.301,.918,.257,.048,.918,-.393,.23,.918,.323,-.116,.918,.38,-.171,.918,-.359,.368,.918,.149,-.373,.918,.139,.181,.917,-.354,.106,.917,.384,-.338,.917,-.211,-.24,.917,.318,-.038,.917,-.397,.296,.917,.268,-.399,.917,.003,.293,.917,-.272,-.032,.917,.398,-.246,.917,-.316,-.336,.916,.217,.187,.916,.354,-.378,.916,-.135,.37,.916,-.156,-.168,.916,.365,-.123,.916,-.382,.349,.916,.199,-.392,.916,.089,.054,.915,.399,-.31,.915,-.257,-.284,.915,.286,.016,.915,-.403,.261,.915,.308,-.4,.915,-.051,-.086,.915,.395,.386,.915,.12,-.366,.914,.172,.154,.914,-.375,.14,.914,.38,-.36,.914,-.186,.391,.914,-.106,-.217,.914,.343,-.405,.914,.036,.274,.914,-.3,.001,.914,.407,-.275,.913,-.3,-.323,.913,.249,.22,.913,.344,-.394,.913,-.105,-.139,.913,.384,-.157,.913,-.377,.371,.913,.173,-.39,.913,.123,.089,.912,.4,-.336,.912,-.235,-.264,.912,.314,-.018,.912,-.41,.29,.912,.29,-.41,.912,-.018,.315,.912,-.264,-.054,.912,.407,-.236,.912,-.337,-.357,.911,.205,.124,.911,-.393,.174,.911,.374,-.381,.911,-.158,.388,.911,-.14,-.191,.911,.366,-.106,.911,-.399,.348,.911,.223,-.407,.911,.071,.252,.911,-.327,.035,.91,.412,-.304,.91,-.28,-.306,.91,.279,.251,.91,.33,-.109,.91,.401,-.19,.91,-.369,.39,.91,.144,-.385,.909,.158,.177,.909,-.376,.123,.909,.397,-.36,.909,-.21,-.241,.909,.34,-.052,.909,-.414,.318,.909,.27,-.417,.909,.016,.297,.909,-.294,-.02,.909,.417,-.267,.908,-.322,-.344,.908,.238,.093,.908,-.408,.207,.908,.364,-.399,.908,-.128,-.163,.908,.386,-.141,.908,-.395,.371,.908,.196,-.406,.908,.106,.07,.907,.414,-.332,.907,-.258,-.287,.907,.308,.003,.907,-.421,.282,.907,.313,-.42,.907,-.04,-.077,.907,.415,.407,.906,.113,-.376,.906,.192,.148,.906,-.396,.158,.906,.392,-.382,.906,-.182,.405,.906,-.124,-.215,.906,.365,-.088,.906,-.414,-.421,.906,.051,.276,.906,-.322,.014,.905,.424,-.297,.905,-.303,-.328,.905,.27,.24,.905,.351,-.133,.905,.405,-.176,.905,-.388,-.403,.904,.141,.106,.904,.414,-.357,.904,-.234,-.264,.904,.336,-.032,.904,-.427,.312,.904,.293,.319,.904,-.285,-.043,.904,.426,-.257,.903,-.343,-.365,.903,.226,.117,.903,-.413,.193,.903,.384,-.402,.903,-.152,.399,.903,-.159,-.187,.903,.387,-.124,.903,-.412,.37,.903,.22,-.422,.903,.087,.05,.902,.428,-.326,.902,-.282,-.31,.902,.301,.273,.902,.335,-.1,.902,.421,-.21,.902,-.378,.411,.901,.137,-.395,.901,.177,.172,.901,-.398,.142,.901,.41,-.381,.901,-.207,-.239,.901,.362,-.068,.901,-.429,.34,.901,.27,-.434,.901,.03,.299,.901,-.315,-.008,.9,.435,-.288,.9,-.326,-.35,.9,.259,.227,.9,.372,-.157,.9,.407,-.16,.9,-.406,.392,.9,.192,-.419,.899,.123,.086,.899,.429,-.354,.899,-.258,-.288,.899,.33,-.01,.899,-.438,.304,.899,.316,-.066,.899,.434,-.244,.898,-.365,.427,.898,.104,-.385,.898,.212,.141,.898,-.416,.177,.898,.402,-.403,.898,-.177,.417,.898,-.142,-.212,.898,.386,-.105,.898,-.428,.366,.898,.245,-.436,.898,.067,.276,.897,-.344,.029,.897,.44,-.319,.897,-.305,-.332,.897,.291,.048,.897,-.439,.261,.897,.357,-.124,.897,.425,-.195,.897,-.398,-.413,.896,.16,.123,.896,.426,-.379,.896,-.231,-.264,.896,.358,-.047,.896,-.442,.333,.896,.294,.322,.896,-.307,-.03,.895,.444,-.278,.895,-.348,.44,.895,.069,-.371,.895,.246,.213,.895,.392,-.422,.895,-.145,-.182,.895,.408,-.142,.895,-.424,.391,.895,.217,-.435,.894,.104,.066,.894,.443,-.348,.894,-.282,-.312,.894,.322,.294,.894,.339,-.09,.894,.44,-.231,.893,-.385,.431,.893,.128,-.404,.893,.196,.16,.893,.42,-.402,.893,-.202,-.236,.893,.383,-.085,.893,-.443,.362,.893,.269,-.449,.893,.046,.3,.892,-.337,.006,.892,.451,-.31,.892,-.329,-.355,.892,.28,.248,.892,.378,-.149,.892,.427,-.179,.892,-.416,.413,.891,.186,-.431,.891,.142,.104,.891,.442,-.375,.891,-.256,-.288,.891,.351,-.025,.891,-.454,.325,.891,.318,-.054,.89,.452,-.265,.89,-.37,.446,.89,.094,-.392,.89,.232,.197,.89,.411,-.423,.89,-.17,-.207,.89,.407,-.123,.89,-.44,.388,.89,.242,-.449,.889,.084,.044,.889,.455,-.34,.889,-.306,-.335,.889,.312,.282,.889,.361,-.115,.889,.444,-.215,.888,-.405,-.423,.888,.179,.142,.888,.437,-.4,.888,-.227,-.261,.888,.379,.355,.888,.294,.324,.887,-.328,-.017,.887,.461,-.299,.887,-.351,.458,.887,.057,-.376,.887,.267,.097,.887,-.451,.233,.887,.399,-.442,.887,-.136,-.175,.887,.428,-.161,.887,-.434,.412,.886,.212,.083,.886,.456,-.369,.886,-.28,-.312,.886,.343,.315,.886,.341,-.079,.885,.458,-.251,.885,-.391,.45,.885,.119,-.412,.885,.216,.18,.885,.43,-.423,.885,-.196,-.232,.885,.404,-.102,.885,-.455,-.463,.884,.062,.021,.884,.466,-.331,.884,-.33,-.358,.884,.301,.269,.884,.383,-.14,.884,.447,-.198,.883,-.424,.433,.883,.179,-.441,.883,.161,.122,.883,.453,-.396,.883,-.252,-.286,.883,.373,-.041,.883,-.468,.346,.883,.318,.347,.882,-.318,-.041,.882,.469,-.286,.882,-.374,.464,.882,.082,-.398,.882,.253,.123,.882,-.455,.217,.882,.418,-.443,.882,-.162,-.2,.882,.427,-.141,.882,-.451,.408,.881,.237,-.461,.881,.101,.061,.881,.469,-.361,.881,-.305,-.336,.881,.334,.303,.881,.364,-.104,.88,.463,-.236,.88,-.412,-.431,.88,.199,.161,.88,.447,-.42,.88,-.221,-.257,.88,.4,-.08,.88,-.469,.376,.88,.292,.324,.879,-.349,-.003,.879,.476,-.32,.879,-.353,.475,.879,.044,-.38,.879,.288,.254,.879,.404,-.46,.879,-.126,-.166,.879,.448,-.18,.878,-.443,.1,.878,.468,-.39,.878,-.277,-.311,.878,.365,.336,.878,.342,-.067,.877,.475,-.272,.877,-.395,.468,.877,.108,-.418,.877,.237,.149,.877,-.457,.199,.877,.437,-.443,.877,-.188,-.226,.877,.425,-.12,.877,-.466,.404,.876,.263,-.475,.876,.079,.037,.876,.481,-.352,.876,-.329,-.359,.876,.322,.29,.876,.386,-.13,.875,.465,-.218,.875,-.431,.14,.875,.463,-.416,.875,-.247,-.283,.875,.394,-.057,.875,-.481,.368,.875,.316,.347,.874,-.339,-.027,.874,.485,-.307,.874,-.376,.481,.874,.07,-.402,.874,.273,.112,.874,-.473,.237,.874,.424,-.462,.874,-.153,-.193,.874,.447,-.16,.873,-.46,.429,.873,.231,-.472,.873,.119,.078,.873,.481,-.383,.873,-.303,-.335,.873,.355,.324,.873,.365,-.092,.872,.48,-.256,.872,-.417,.47,.872,.134,-.438,.872,.219,.18,.872,.455,-.44,.872,-.214,-.252,.872,.42,-.098,.872,-.48,.397,.871,.288,.013,.871,.491,-.341,.871,-.353,-.382,.871,.309,.275,.871,.408,-.157,.87,.467,-.2,.87,-.45,.451,.87,.197,.118,.87,.479,-.411,.87,-.273,-.308,.87,.386,.357,.87,.341,-.053,.869,.491,-.293,.869,-.398,.485,.869,.096,-.423,.869,.257,.138,.869,-.475,.219,.869,.444,-.462,.869,-.179,-.219,.869,.445,-.139,.868,-.476,.054,.868,.493,-.373,.868,-.328,.497,.868,-.011,-.359,.868,.343,.311,.868,.388,-.119,.867,.483,-.239,.867,-.437,.159,.867,.472,-.437,.867,-.241,-.278,.867,.414,-.075,.867,-.493,.389,.866,.314,-.012,.866,.5,-.328,.866,-.377,.497,.866,.056,-.404,.866,.294,.258,.866,.429,-.48,.866,-.142,-.184,.865,.466,-.18,.865,-.468,.095,.865,.493,-.333,.865,.376,.346,.865,.365,-.079,.864,.497,-.277,.864,-.42,.488,.864,.123,-.443,.864,.239,.165,.864,-.476,.2,.864,.462,-.46,.864,-.206,-.246,.864,.44,-.116,.863,-.491,.417,.863,.283,.029,.863,.504,-.362,.863,-.352,-.383,.863,.33,.296,.863,.41,-.146,.862,.485,-.22,.862,-.456,.137,.862,.488,-.304,.862,.406,-.05,.862,-.505,.378,.861,.339,-.039,.861,.507,-.314,.861,-.4,.502,.861,.083,-.426,.861,.278,.126,.861,-.493,.24,.861,.449,-.48,.861,-.169,-.211,.86,.464,.444,.86,.251,.071,.86,.505,-.358,.86,.364,.332,.86,.389,-.107,.859,.5,-.259,.859,-.441,.489,.859,.15,-.462,.859,.22,.179,.859,.48,-.272,.859,.434,-.093,.858,-.504,.409,.858,.309,.003,.858,.513,-.349,.858,-.376,.279,.858,.432,-.173,.857,.485,-.2,.857,-.475,.468,.857,.215,-.491,.857,.157,.114,.857,.503,-.33,.857,.397,.367,.856,.363,-.065,.856,.513,-.298,.856,-.422,.505,.856,.11,.154,.856,-.494,.22,.856,.468,-.479,.856,-.197,-.238,.855,.46,-.135,.855,-.5,.438,.855,.277,.046,.855,.517,-.383,.855,-.35,-.382,.855,.351,.317,.855,.412,-.134,.854,.502,-.24,.854,-.461,.22,.854,-.472,.157,.854,.496,-.299,.854,.427,-.068,.853,-.517,.399,.853,.335,-.023,.853,.521,-.335,.853,-.4,.518,.853,.069,.114,.853,-.51,.261,.853,.453,-.201,.852,.483,-.178,.852,-.492,.09,.852,.516,.522,.852,-.044,-.355,.852,.385,.353,.851,.388,-.093,.851,.517,-.28,.851,-.444,.507,.851,.138,.182,.851,-.493,.199,.851,.486,-.476,.851,-.224,-.265,.85,.454,-.111,.85,-.514,.43,.85,.304,.02,.85,.526,-.371,.85,-.375,-.406,.85,.337,.3,.85,.434,-.162,.849,.502,-.22,.849,-.48,-.498,.849,.177,.133,.849,.512,-.325,.849,.417,-.042,.848,-.528,.388,.848,.361,-.051,.848,.527,-.319,.848,-.423,.142,.848,-.511,.241,.848,.473,-.229,.847,.479,-.155,.847,-.508,.458,.847,.27,.064,.847,.528,-.38,.847,.372,.338,.846,.412,-.121,.846,.519,-.261,.846,-.465,.21,.846,-.49,.177,.846,.504,-.292,.845,.447,-.086,.845,-.527,.42,.845,.331,-.007,.845,.535,-.356,.845,-.399,.282,.845,.455,-.19,.844,.501,-.198,.844,-.498,.483,.844,.234,.108,.844,.526,.533,.844,-.062,-.351,.844,.406,.374,.843,.386,-.079,.843,.532,-.302,.843,-.445,.523,.843,.125,.17,.843,-.511,.22,.843,.492,-.494,.843,-.214,-.257,.842,.474,-.131,.842,-.523,.45,.842,.297,.038,.842,.538,-.405,.842,.358,.321,.841,.435,-.15,.841,.52,-.241,.841,-.484,-.504,.841,.198,.238,.841,-.486,.153,.841,.519,-.319,.84,.438,-.06,.84,-.539,.408,.84,.357,-.035,.84,.541,-.34,.84,-.423,.537,.84,.082,.129,.84,-.528,.262,.84,.476,-.219,.839,.498,-.175,.839,-.515,.477,.839,.262,.083,.839,.538,.544,.839,-.035,-.377,.839,.393,.359,.838,.41,-.107,.838,.535,-.282,.838,-.467,.524,.838,.154,.199,.838,-.509,.197,.838,.51,-.285,.837,.467,-.105,.837,-.537,.44,.837,.325,.01,.837,.547,-.377,.837,-.397,.303,.836,.457,-.178,.836,.519,-.219,.836,-.503,.501,.836,.223,-.521,.836,.174,.128,.836,.534,-.346,.835,.427,-.033,.835,-.549,.395,.835,.382,-.063,.835,.547,-.323,.835,-.446,.158,.835,-.528,.24,.835,.496,-.512,.834,-.203,-.247,.834,.493,-.151,.834,-.531,.469,.834,.29,.056,.834,.549,-.402,.834,.379,.342,.833,.434,-.136,.833,.536,-.262,.833,-.487,-.509,.833,.218,.228,.833,-.505,.173,.833,.526,-.312,.832,.458,-.079,.832,-.549,.429,.832,.351,-.018,.832,.555,-.361,.832,-.421,.283,.831,.478,-.208,.831,.516,-.195,.831,-.521,.496,.831,.252,.102,.831,.547,.554,.831,-.054,-.373,.83,.414,-.005,.83,-.557,.38,.83,.408,-.092,.83,.55,-.304,.83,-.468,.54,.83,.14,.187,.83,-.526,.218,.83,.514,-.276,.829,.486,-.125,.829,-.545,.46,.829,.317,.028,.829,.559,.324,.828,.457,-.166,.828,.536,.519,.828,.212,-.526,.828,.195,.257,.828,-.499,.148,.828,.541,-.34,.827,.447,-.051,.827,-.559,.416,.827,.378,-.047,.827,.56,-.344,.827,-.445,.554,.827,.096,.144,.827,-.544,.262,.826,.499,-.237,.826,.511,-.171,.826,-.537,.489,.826,.281,.075,.826,.559,.564,.826,-.026,-.398,.825,.4,.024,.825,-.564,.364,.825,.432,-.122,.825,.552,-.283,.825,-.489,.216,.825,-.523,.194,.825,.532,-.304,.824,.477,-.098,.824,-.558,.449,.824,.345,-0,.824,.567,-.383,.824,-.418,.304,.823,.479,-.195,.823,.533,-.216,.823,-.525,.514,.823,.241,.122,.823,.555,.564,.822,-.073,-.367,.822,.435,-.023,.822,-.569,.401,.822,.404,-.076,.822,.564,-.325,.822,-.468,.174,.822,-.543,.239,.821,.518,-.266,.821,.505,.48,.821,.309,.047,.821,.569,.053,.82,-.569,.345,.82,.456,-.152,.82,.552,-.261,.82,-.51,-.531,.82,.216,.246,.82,-.518,.168,.82,.548,-.332,.819,.467,-.07,.819,-.569,.437,.819,.372,-.03,.819,.573,-.365,.819,-.443,.129,.818,-.56,.283,.818,.5,-.225,.818,.529,-.192,.818,-.542,.508,.818,.271,.094,.818,.568,-.394,.817,.421,.006,.817,-.576,.385,.817,.429,-.106,.817,.567,-.304,.817,-.49,.204,.817,-.54,.215,.816,.536,-.295,.816,.497,-.118,.816,-.566,.469,.816,.337,.018,.816,.578,.326,.815,.479,-.182,.815,.55,-.238,.815,-.529,.532,.815,.229,.275,.815,-.511,.142,.815,.562,-.36,.814,.455,-.042,.814,-.579,.422,.814,.399,-.06,.814,.578,-.346,.814,-.467,.16,.813,-.559,.26,.813,.52,-.255,.813,.523,-.166,.813,-.558,.499,.813,.3,.066,.813,.579,.583,.812,-.015,-.42,.812,.405,.036,.812,-.582,.367,.812,.454,-.137,.812,.568,-.282,.812,-.511,.554,.812,.186,-.534,.812,.237,.234,.812,-.535,.189,.811,.553,-.324,.811,.487,-.09,.811,-.578,.457,.811,.365,-.012,.811,.585,.114,.81,-.575,.304,.81,.501,-.212,.81,.547,-.213,.81,-.547,.526,.81,.259,.114,.81,.576,.584,.809,-.064,-.388,.809,.441,-.012,.809,-.587,.406,.809,.425,-.09,.809,.581,-.326,.809,-.49,.571,.809,.141,.19,.808,-.557,.236,.808,.539,-.285,.808,.516,-.139,.808,-.573,.489,.808,.329,.037,.808,.589,-.445,.807,.387,.066,.807,-.586,.347,.807,.477,-.168,.807,.566,-.259,.807,-.531,.55,.807,.217,-.552,.807,.212,.264,.807,-.529,.163,.806,.568,-.352,.806,.475,-.061,.806,-.589,.443,.806,.393,-.042,.806,.591,-.368,.806,-.464,.585,.806,.094,.145,.805,-.575,.282,.805,.522,-.243,.805,.541,-.187,.805,-.563,.518,.805,.289,.086,.805,.588,-.414,.804,.426,.018,.804,-.594,-.121,.804,.582,-.304,.804,-.511,.57,.804,.172,.221,.803,-.553,.211,.803,.557,-.314,.803,.506,.477,.803,.357,.007,.803,.596,.326,.802,.5,-.199,.802,.563,-.234,.802,-.55,.544,.802,.247,.294,.802,-.521,.135,.801,.583,.592,.801,-.084,-.38,.801,.462,-.031,.801,-.598,.427,.801,.42,-.073,.801,.595,-.348,.801,-.488,.586,.801,.125,.176,.8,-.573,.258,.8,.541,-.273,.8,.534,-.159,.8,-.579,.509,.8,.319,.056,.8,.598,.601,.799,-.004,-.441,.799,.409,.049,.799,-.599,.369,.799,.475,-.152,.799,.582,-.281,.799,-.532,.567,.799,.203,-.555,.799,.233,.252,.798,-.547,.184,.798,.573,-.343,.798,.495,.463,.798,.386,-.024,.798,.603,.599,.797,.077,.129,.797,-.59,.304,.797,.522,-.23,.797,.559,-.208,.797,-.567,.537,.797,.278,.324,.797,-.511,.106,.796,.595,-.408,.796,.447,-.001,.796,-.605,.41,.796,.446,-.105,.796,.597,-.326,.796,-.511,.585,.796,.156,.207,.795,-.57,.232,.795,.56,-.303,.795,.525,-.131,.795,-.592,.497,.795,.348,.026,.795,.607,-.466,.794,.39,.08,.794,-.602,.348,.794,.498,-.184,.794,.58,-.256,.794,-.552,.562,.794,.234,.282,.793,-.539,.156,.793,.588,-.372,.793,.482,-.051,.793,-.607,.448,.793,.413,-.055,.793,.607,-.369,.793,-.485,.6,.792,.108,.16,.792,-.589,.279,.792,.543,-.261,.792,.552,-.181,.792,-.583,.528,.792,.308,.076,.791,.606,.611,.791,-.023,-.435,.791,.43,.03,.791,-.611,.39,.791,.471,-.136,.791,.597,-.303,.791,-.532,.583,.791,.188,.238,.79,-.564,.205,.79,.577,-.333,.79,.515,.484,.79,.377,-.005,.79,.614,.611,.789,.059,-.49,.789,.37,.325,.789,.521,-.216,.789,.576,-.23,.789,-.57,.555,.789,.265,.313,.788,-.53,.127,.788,.602,-.401,.788,.467,-.02,.788,-.615,.431,.788,.44,-.087,.788,.61,-.348,.788,-.509,.6,.787,.14,.192,.787,-.586,.254,.787,.562,-.292,.787,.544,-.152,.787,-.598,.516,.787,.338,.046,.786,.616,.618,.786,.008,-.461,.786,.411,.062,.786,-.615,.37,.786,.496,-.278,.786,-.553,.578,.786,.22,.27,.785,-.557,.178,.785,.593,-.363,.785,.502,.469,.785,.406,-.037,.785,.619,.614,.784,.091,.144,.784,-.604,.301,.784,.543,-.247,.784,.57,-.203,.784,-.587,.546,.784,.296,.097,.783,.614,-.428,.783,.451,.011,.783,-.622,.412,.783,.466,-.119,.783,.611,-.325,.783,-.531,.598,.782,.172,.224,.782,-.581,.227,.782,.58,-.322,.782,.534,-.123,.782,-.611,.504,.782,.368,.015,.781,.624,.623,.781,.04,.094,.781,-.617,.347,.781,.519,-.201,.781,.592,-.252,.781,-.572,.572,.781,.252,.301,.78,-.548,.148,.78,.608,-.392,.78,.488,-.04,.78,-.625,.452,.78,.433,-.069,.78,.623,-.37,.779,-.506,.614,.779,.123,.177,.779,-.601,.276,.779,.563,-.279,.779,.562,-.174,.779,-.603,.536,.779,.327,.066,.778,.624,.628,.778,-.012,-.455,.778,.433,.043,.778,-.627,.391,.778,.492,-.152,.778,.61,-.3,.778,-.553,.595,.777,.205,.256,.777,-.575,.199,.777,.597,-.353,.777,.522,-.092,.777,-.623,.489,.777,.397,-.018,.776,.63,.626,.776,.073,.127,.776,-.618,.324,.776,.541,-.233,.776,.587,-.225,.776,-.59,.564,.776,.283,.118,.775,.62,-.421,.775,.472,-.009,.775,-.632,.433,.775,.46,-.102,.775,.624,-.347,.774,-.529,.613,.774,.156,.249,.774,.582,-.31,.774,.552,-.144,.774,-.617,.523,.774,.357,.035,.773,.633,.634,.773,.021,-.481,.773,.413,.076,.773,-.63,.369,.773,.516,-.185,.773,.607,-.274,.773,-.573,.589,.772,.237,.288,.772,-.566,.17,.772,.612,-.382,.772,.508,-.061,.772,-.633,.473,.772,.426,-.05,.771,.634,-.392,.771,-.502,.628,.771,.105,.16,.771,-.616,.298,.771,.563,-.265,.771,.579,-.196,.771,-.606,.554,.771,.315,.087,.77,.632,-.448,.77,.454,.024,.77,-.638,.413,.77,.486,-.135,.77,.624,-.322,.769,-.551,.61,.769,.189,.242,.769,-.592,.222,.769,.6,-.341,.769,.541,-.114,.769,-.629,.509,.769,.387,.002,.768,.64,.638,.768,.054,-.507,.768,.392,.109,.768,-.631,.346,.768,.539,-.218,.768,.603,-.247,.768,-.592,.582,.767,.27,.14,.767,.626,-.412,.767,.492,-.029,.767,-.641,.455,.767,.453,-.083,.766,.637,.627,.766,.139,.193,.766,-.613,.272,.766,.583,-.297,.766,.57,-.166,.766,-.621,.542,.766,.346,.056,.765,.641,-.475,.765,.435,.057,.765,-.642,.391,.765,.512,-.168,.765,.622,-.297,.764,-.572,.605,.764,.222,.192,.764,.616,-.372,.764,.528,-.082,.764,-.64,.493,.764,.417,-.031,.763,.645,.64,.763,.087,.143,.763,-.63,.321,.763,.561,-.25,.763,.596,-.218,.763,-.609,.572,.762,.302,.351,.762,-.544,.109,.762,.638,-.44,.762,.475,.004,.762,-.648,.435,.762,.48,-.117,.761,.638,-.345,.761,-.549,.625,.761,.172,.226,.761,-.608,.244,.761,.601,-.329,.761,.56,-.136,.761,-.635,.529,.761,.377,.023,.76,.649,.649,.76,.034,.091,.76,-.644,.368,.76,.536,-.201,.76,.619,-.269,.759,-.592,.599,.759,.255,.162,.759,.63,-.402,.759,.513,-.05,.759,-.65,.476,.759,.445,-.064,.758,.649,.641,.758,.121,.176,.758,-.628,.294,.758,.582,-.283,.758,.588,-.189,.758,-.625,.561,.757,.333,.381,.757,-.53,.077,.757,.649,-.468,.757,.456,.037,.757,-.653,.413,.757,.506,-.15,.756,.637,-.319,.756,-.571,.621,.756,.206,.215,.756,.618,-.36,.756,.547,-.104,.756,-.647,.514,.756,.407,-.01,.755,.655,.652,.755,.068,.124,.755,-.644,.343,.755,.559,-.235,.755,.613,-.241,.754,-.611,.59,.754,.288,.131,.754,.644,-.431,.754,.496,-.017,.754,-.657,.456,.754,.473,-.098,.753,.65,-.367,.753,-.546,.639,.753,.154,.21,.753,-.624,.267,.753,.602,-.315,.753,.578,-.158,.753,-.639,.548,.752,.365,.044,.752,.657,.659,.752,.014,-.495,.752,.435,.071,.752,-.656,.39,.752,.532,-.184,.751,.634,-.292,.751,-.592,.615,.751,.239,.185,.751,.634,-.391,.751,.532,-.071,.751,-.657,.496,.751,.436,-.044,.75,.66,.653,.75,.102,.158,.75,-.642,.317,.75,.581,-.268,.75,.605,-.211,.749,-.627,.58,.749,.32,.37,.749,-.55,.099,.749,.655,.661,.749,-.041,-.46,.749,.477,.435,.749,.5,-.132,.748,.65,-.342,.748,-.569,.636,.748,.189,.238,.748,.62,-.348,.748,.566,-.126,.748,-.652,.534,.747,.396,.011,.747,.665,.663,.747,.048,.105,.747,-.657,.366,.747,.555,-.218,.746,.629,-.264,.746,-.611,.607,.746,.273,.153,.746,.648,-.421,.746,.516,-.038,.746,-.665,.478,.746,.465,-.078,.745,.662,.653,.745,.136,.193,.745,-.639,.289,.745,.601,-.301,.745,.596,-.18,.744,-.643,.567,.744,.352,.401,.744,-.535,.668,.744,-.007,-.488,.744,.457,.051,.744,-.667,.413,.744,.526,-.167,.743,.648,-.315,.743,-.59,.631,.743,.223,.207,.743,.636,-.379,.743,.552,-.093,.743,-.663,.517,.742,.426,-.024,.742,.67,.665,.742,.082,.14,.742,-.656,.34,.742,.578,-.252,.741,.622,-.234,.741,-.629,.598,.741,.306,.357,.741,-.569,.121,.741,.661,-.451,.741,.498,-.004,.741,-.672,.457,.741,.493,-.113,.74,.663,-.364,.74,-.565,.651,.74,.171,.227,.74,-.633,.261,.74,.62,-.334,.74,.584,-.149,.739,-.657,.032,.739,.673,.673,.739,.027,.086,.739,-.669,.388,.739,.551,-.201,.738,.644,-.287,.738,-.611,.624,.738,.257,.176,.738,.652,-.41,.738,.536,-.06,.738,-.673,.499,.737,.456,-.058,.737,.673,.666,.737,.117,.175,.737,-.653,.312,.737,.6,-.286,.736,.613,-.203,.736,-.645,.586,.736,.339,.389,.736,-.554,.088,.736,.671,.677,.736,-.029,-.48,.736,.478,.435,.736,.52,-.148,.735,.661,-.338,.735,-.588,.646,.735,.205,.261,.735,-.626,.23,.735,.638,-.366,.735,.571,-.116,.734,-.669,.537,.734,.415,-.002,.734,.679,.676,.734,.062,-.541,.734,.411,.121,.734,-.669,.363,.734,.575,-.236,.733,.638,-.257,.733,-.629,.615,.733,.29,.144,.733,.665,-.441,.733,.519,-.026,.733,-.68,.478,.732,.484,-.093,.732,.675,.664,.732,.152,.21,.732,-.649,.284,.732,.62,-.319,.731,.602,-.171,.731,-.66,.572,.731,.371,.054,.731,.68,.683,.731,.006,-.507,.731,.457,.065,.731,-.68,.411,.731,.545,-.183,.73,.658,-.31,.73,-.609,.64,.73,.24,.199,.73,.654,-.398,.73,.556,-.082,.729,-.679,.519,.729,.445,-.037,.729,.683,.678,.729,.097,.156,.729,-.667,-.27,.728,.63,-.226,.728,-.647,.604,.728,.324,.11,.728,.677,-.47,.728,.5,.009,.728,-.686,.457,.727,.512,-.129,.727,.674,-.361,.727,-.584,.661,.727,.187,.244,.727,-.642,.254,.727,.638,-.353,.726,.59,-.139,.726,-.673,.019,.726,.687,.687,.726,.041,.101,.726,-.681,.385,.726,.57,-.218,.725,.653,-.28,.725,-.629,.632,.725,.274,.167,.725,.668,-.429,.725,.539,-.048,.724,-.688,.5,.724,.475,-.073,.724,.686,.677,.724,.133,.191,.724,-.663,.307,.724,.618,-.304,.723,.62,-.195,.723,-.663,.076,.723,.687,-.499,.723,.479,.045,.723,-.69,-.164,.722,.672,-.333,.722,-.606,.655,.722,.222,.279,.722,-.633,.222,.722,.656,-.385,.721,.576,-.105,.721,-.685,.54,.721,.434,-.016,.721,.693,.689,.721,.077,.137,.721,-.68,.359,.721,.594,-.253,.72,.646,-.25,.72,-.647,.621,.72,.309,.133,.72,.681,-.46,.72,.521,-.013,.719,-.694,.478,.719,.504,-.109,.719,.686,-.384,.719,-.58,.674,.719,.168,.227,.719,-.657,.277,.719,.638,-.338,.718,.608,-.162,.718,-.677,.576,.718,.39,.041,.718,.695,.696,.718,.02,.408,.717,.565,-.2,.717,.668,-.304,.717,-.627,.648,.717,.257,-.417,.716,.559,-.07,.716,-.694,.521,.716,.465,-.052,.716,.696,.689,.716,.112,.172,.716,-.677,.33,.716,.616,-.288,.715,.637,-.218,.715,-.664,.609,.715,.342,.099,.715,.692,-.489,.715,.5,.023,.714,-.699,-.145,.714,.685,-.356,.714,-.603,.67,.714,.204,.262,.714,-.65,.246,.714,.656,-.371,.713,.594,-.128,.713,-.689,.006,.713,.701,.699,.713,.055,-.553,.713,.432,.382,.712,.589,-.235,.712,.661,-.273,.712,-.647,.638,.712,.292,.157,.712,.685,-.448,.711,.541,-.035,.711,-.702,.5,.711,.494,-.088,.711,.698,.208,.711,-.672,.3,.711,.636,-.322,.71,.626,-.185,.71,-.679,.064,.71,.701,.705,.71,-.002,.059,.709,-.702,.431,.709,.558,-.181,.709,.682,-.327,.709,-.625,.663,.709,.24,.214,.709,.672,-.404,.708,.579,-.093,.708,-.7,.541,.708,.453,-.03,.708,.706,.701,.708,.092,.153,.708,-.69,-.271,.707,.653,-.242,.707,-.665,.627,.707,.327,.122,.707,.697,.001,.706,-.708,-.124,.706,.697,-.379,.706,-.598,.684,.706,.185,.244,.706,-.665,.27,.706,.655,-.356,.705,.613,-.151,.705,-.693,.028,.705,.709,.709,.705,.034,.405,.704,.583,-.217,.704,.676,-.297,.704,-.645,.655,.704,.275,.18,.704,.687,-.436,.703,.561,-.058,.703,-.709,.521,.703,.484,-.067,.703,.708,.7,.703,.128,.189,.703,-.686,.324,.702,.634,-.306,.702,.643,-.209,.702,-.681,.087,.702,.707,-.508,.701,.5,.453,.701,.55,-.161,.701,.695,-.351,.701,-.621,.678,.701,.221,.237,.701,.673,-.39,.7,.598,-.117,.7,-.704,-.008,.7,.714,.711,.7,.07,.377,.699,.607,-.253,.699,.669,-.265,.699,-.664,.644,.699,.31,.146,.699,.7,-.467,.698,.542,-.022,.698,-.716,.499,.698,.513,-.103,.698,.709,-.403,.698,-.592,.225,.698,-.68,.293,.697,.654,-.341,.697,.631,-.175,.697,-.695,.051,.697,.716,.717,.697,.011,.074,.696,-.714,.428,.696,.577,-.197,.696,.69,-.321,.696,-.643,.671,.696,.257,.204,.696,.689,-.423,.695,.581,-.081,.695,-.714,.542,.695,.472,-.045,.695,.718,.348,.694,.63,-.289,.694,.66,-.233,.694,-.681,.111,.694,.712,-.498,.693,.521,.015,.693,-.721,-.14,.693,.707,-.374,.693,-.616,.692,.693,.202,.261,.692,.672,-.375,.692,.617,-.14,.692,-.708,.015,.692,.722,.721,.692,.048,-.564,.691,.451,.111,.691,-.714,.4,.691,.602,-.234,.691,.684,-.289,.691,-.662,.661,.691,.293,.17,.691,.703,-.455,.69,.563,-.045,.69,-.722,.521,.69,.502,-.082,.69,.719,.71,.69,.144,.206,.689,-.694,.317,.689,.651,-.324,.689,.648,-.199,.689,-.697,.075,.689,.721,.725,.688,-.011,.052,.688,-.724,.45,.688,.569,-.177,.688,.704,-.345,.688,-.639,.686,.688,.238,.228,.687,.689,-.409,.687,.601,-.105,.687,-.719,-.022,.687,.727,-.59,.686,.425,.149,.686,-.712,.371,.686,.625,-.27,.686,.675,-.257,.686,-.681,.649,.686,.329,.134,.686,.716,.725,.685,-.071,-.486,.685,.542,-.008,.685,-.728,.498,.685,.532,-.119,.685,.719,-.398,.685,-.611,.285,.684,.671,-.359,.684,.635,-.164,.684,-.711,.038,.684,.729,.73,.683,.026,.09,.683,-.725,.423,.683,.595,-.215,.683,.698,-.314,.683,-.66,.677,.683,.275,.194,.682,.705,-.442,.682,.583,-.068,.682,-.728,.542,.682,.491,-.06,.682,.729,.186,.681,-.708,.341,.681,.648,-.307,.681,.665,-.223,.681,-.698,.098,.681,.726,.732,.68,-.035,-.157,.68,.716,-.368,.68,-.634,.252,.679,.689,-.393,.679,.62,-.129,.679,-.723,.001,.679,.734,-.583,.678,.448,.395,.678,.62,-.252,.678,.691,-.281,.678,-.679,.666,.678,.311,.73,.677,-.095,-.474,.677,.563,-.031,.677,-.735,.52,.677,.521,-.097,.677,.73,.719,.677,.161,.223,.676,-.702,.31,.676,.668,-.342,.676,.653,-.189,.676,-.712,.062,.676,.735,.737,.675,.003,.067,.675,-.735,.447,.675,.587,-.194,.675,.712,-.338,.675,-.656,.692,.675,.256,.218,.674,.705,-.427,.674,.603,-.092,.674,-.733,-.037,.674,.738,.165,.673,-.721,.365,.673,.643,-.288,.673,.681,-.248,.673,-.697,.122,.672,.73,.738,.672,-.058,.007,.672,-.74,.495,.672,.55,-.135,.672,.728,-.392,.672,-.629,.277,.671,.688,-.377,.671,.638,-.153,.671,-.726,.024,.671,.741,.419,.67,.613,-.232,.67,.705,-.306,.67,-.677,.683,.67,.293,.183,.669,.72,-.46,.669,.584,-.055,.669,-.741,.541,.669,.51,-.075,.669,.74,.203,.668,-.716,.334,.668,.665,-.325,.668,.67,-.213,.668,-.713,.086,.667,.74,.745,.667,-.021,.045,.667,-.744,-.174,.667,.725,-.362,.667,-.652,.243,.666,.705,-.412,.666,.622,-.116,.666,-.737,-.014,.666,.746,.144,.665,-.733,.389,.665,.637,-.269,.665,.697,-.272,.665,-.696,.671,.665,.329,.147,.664,.733,.743,.664,-.082,-.017,.664,-.748,.518,.664,.54,-.114,.664,.739,-.416,.664,-.622,.727,.663,.178,.301,.663,.685,-.361,.663,.656,-.177,.663,-.727,.622,.663,.417,.048,.662,.748,.749,.662,.018,.083,.662,-.745,-.212,.662,.719,-.33,.662,-.673,.698,.662,.274,.208,.661,.721,-.446,.661,.604,-.079,.661,-.746,.562,.661,.497,-.052,.661,.749,.182,.66,-.729,.358,.66,.66,-.306,.66,.686,-.238,.66,-.713,.11,.659,.744,.751,.659,-.045,.021,.659,-.752,-.152,.659,.737,-.386,.659,-.646,.267,.658,.704,-.396,.658,.641,-.141,.658,-.74,.604,.658,.451,.01,.657,.753,.122,.657,-.744,.413,.657,.631,-.249,.657,.712,-.297,.657,-.693,.687,.657,.311,.172,.656,.735,.747,.656,-.107,-.479,.656,.583,-.041,.656,-.754,.539,.656,.528,-.091,.656,.75,.22,.655,-.723,.326,.655,.682,-.343,.655,.674,-.202,.655,-.728,.641,.655,.401,.072,.654,.753,.756,.654,-.006,.06,.654,-.754,-.191,.654,.732,-.354,.654,-.669,.713,.653,.254,.232,.653,.721,-.431,.653,.623,-.103,.653,-.75,.583,.653,.484,-.029,.652,.757,.16,.652,-.741,.382,.652,.655,-.287,.652,.702,-.263,.652,-.712,.135,.651,.747,.756,.651,-.069,-.002,.651,-.759,.515,.651,.558,-.13,.651,.748,-.41,.65,-.64,.734,.65,.195,.292,.65,.701,-.379,.65,.659,-.166,.65,-.742,.623,.65,.435,.034,.649,.76,-.582,.649,.489,.099,.649,-.754,.437,.649,.623,-.229,.649,.726,-.322,.649,-.69,.196,.648,.736,-.464,.648,.604,-.065,.648,-.759,.561,.648,.516,-.068,.647,.759,.199,.647,-.736,.35,.647,.677,-.324,.647,.69,-.227,.647,-.728,.659,.647,.384,.097,.646,.757,.763,.646,-.03,.037,.646,-.763,-.169,.646,.745,-.379,.645,-.663,.257,.645,.719,-.414,.645,.642,-.128,.645,-.754,.604,.645,.469,-.005,.644,.765,.138,.644,-.752,.406,.644,.648,-.267,.644,.717,-.287,.644,-.709,.16,.643,.749,.76,.643,-.093,-.027,.643,-.766,.537,.643,.547,-.107,.642,.759,.317,.642,.698,-.361,.642,.677,-.191,.642,-.743,.643,.642,.419,.058,.641,.765,.076,.641,-.764,-.208,.641,.739,-.346,.64,-.686,.718,.64,.272,.222,.64,.736,-.449,.64,.624,-.09,.64,-.763,.582,.64,.502,-.044,.639,.768,.177,.639,-.748,.375,.639,.672,-.305,.639,.706,-.252,.639,-.727,.677,.638,.366,.122,.638,.76,.768,.638,-.055,.013,.638,-.77,.511,.638,.576,-.147,.637,.756,-.403,.637,-.657,.741,.637,.212,.283,.637,.717,-.153,.637,-.756,.624,.637,.454,.019,.636,.771,-.6,.636,.485,.115,.636,-.763,.43,.636,.641,-.247,.636,.732,-.312,.635,-.706,.185,.635,.75,.763,.635,-.118,-.051,.635,-.771,.559,.635,.534,-.084,.634,.768,.342,.634,.694,-.343,.634,.694,-.216,.634,-.743,.661,.633,.402,.083,.633,.77,.774,.633,-.016,.052,.633,-.773,-.186,.632,.752,-.371,.632,-.68,.247,.632,.735,-.115,.632,-.767,.603,.632,.488,-.02,.631,.775,.155,.631,-.76,.399,.631,.665,-.285,.631,.722,-.277,.63,-.725,.147,.63,.763,.773,.63,-.08,-.012,.63,-.777,.533,.63,.565,-.124,.629,.767,-.427,.629,-.649,.308,.629,.714,-.179,.629,-.757,.643,.628,.438,.044,.628,.777,.092,.628,-.773,.454,.628,.632,-.225,.627,.745,-.337,.627,-.702,.723,.627,.29,.21,.627,.75,-.468,.627,.623,-.076,.627,-.776,.58,.627,.52,-.06,.626,.777,.195,.626,-.755,.367,.626,.688,-.323,.626,.71,-.241,.625,-.742,.679,.625,.384,.108,.625,.773,.78,.625,-.04,.028,.625,-.78,-.163,.624,.764,-.395,.624,-.674,.272,.624,.733,-.14,.624,-.769,.623,.623,.472,.004,.623,.782,.132,.623,-.771,.424,.623,.658,-.264,.622,.737,-.303,.622,-.722,.172,.622,.764,.776,.622,-.105,-.037,.622,-.782,.556,.622,.552,-.1,.621,.777,.333,.621,.71,-.361,.621,.696,-.204,.62,-.757,.662,.62,.421,.069,.62,.781,.068,.62,-.782,-.203,.619,.758,-.362,.619,-.697,.236,.619,.749,-.102,.619,-.779,.601,.618,.506,-.036,.618,.785,.172,.618,-.767,.391,.618,.682,-.303,.617,.726,-.267,.617,-.74,.697,.617,.366,.134,.617,.776,.784,.617,-.066,.003,.617,-.787,.529,.617,.583,-.14,.616,.775,-.42,.616,-.666,.76,.616,.208,.298,.616,.73,-.166,.615,-.771,.643,.615,.456,.029,.615,.788,-.608,.615,.503,.108,.615,-.781,.448,.615,.649,-.243,.614,.751,-.328,.614,-.718,.727,.614,.308,.198,.614,.764,-.486,.614,.622,-.062,.614,-.787,.577,.613,.539,-.076,.613,.786,.358,.613,.705,-.342,.612,.713,-.23,.612,-.756,.68,.612,.403,.095,.612,.785,.791,.612,-.026,.044,.612,-.79,-.181,.611,.771,-.387,.611,-.69,.261,.611,.747,-.127,.61,-.782,.622,.61,.491,-.011,.61,.792,.149,.61,-.779,.416,.61,.675,-.282,.609,.741,-.292,.609,-.737,.159,.609,.777,.788,.609,-.091,-.022,.609,-.793,.552,.608,.57,-.117,.608,.785,.772,.608,.185,.323,.608,.726,-.379,.607,.698,-.192,.607,-.771,.662,.607,.439,.055,.607,.793,.084,.607,-.79,-.221,.606,.764,-.353,.606,-.713,.224,.606,.764,-.087,.605,-.791,.599,.605,.524,-.052,.605,.794,-.321,.604,.729,-.256,.604,-.755,.698,.604,.384,.12,.604,.788,.796,.604,-.051,.019,.604,-.797,.525,.603,.601,-.158,.603,.782,-.412,.603,-.683,.287,.603,.745,-.416,.602,.681,-.153,.602,-.783,.642,.602,.474,.014,.602,.798,.125,.602,-.789,.441,.602,.666,-.261,.601,.755,-.318,.601,-.733,.185,.601,.778,-.504,.601,.62,-.047,.6,-.798,.574,.6,.557,-.093,.6,.795,.348,.6,.72,-.36,.599,.715,-.218,.599,-.77,.681,.599,.421,.08,.599,.797,.06,.599,-.799,-.198,.598,.776,-.378,.598,-.706,.25,.598,.762,-.113,.597,-.794,.62,.597,.509,-.027,.597,.802,.797,.597,.097,.166,.597,-.785,.408,.597,.691,-.3,.596,.744,-.281,.596,-.752,.146,.596,.79,.8,.596,-.077,-.006,.595,-.803,.547,.595,.588,-.134,.595,.792,.313,.595,.741,-.398,.594,.699,-.179,.594,-.784,.04,.594,.804,.804,.594,.031,-.614,.594,.52,.101,.594,-.798,.465,.593,.657,-.239,.593,.769,-.343,.593,-.728,.211,.593,.777,-.488,.592,.641,-.073,.592,-.802,.596,.592,.543,-.068,.592,.803,.794,.592,.138,.374,.592,.714,-.34,.591,.731,-.244,.591,-.769,.699,.591,.402,.106,.591,.8,.035,.59,-.806,.519,.59,.618,-.175,.59,.788,-.404,.59,-.699,.276,.59,.759,-.139,.589,-.796,.64,.589,.493,-.002,.589,.808,.805,.589,.072,.142,.589,-.796,.433,.588,.683,-.279,.588,.759,-.307,.588,-.748,.172,.588,.791,-.032,.587,-.809,.57,.587,.575,-.109,.587,.802,.338,.587,.736,-.378,.586,.716,-.205,.586,-.784,.065,.586,.808,.811,.586,.005,-.601,.586,.544,.076,.585,-.807,.489,.585,.647,-.216,.585,.782,-.369,.585,-.722,.238,.585,.776,-.099,.584,-.806,.617,.584,.527,-.043,.584,.811,.804,.584,.114,.184,.584,-.791,.399,.583,.707,-.319,.583,.747,-.27,.583,-.766,.132,.583,.802,.009,.582,-.813,.542,.582,.606,-.151,.582,.799,.302,.582,.756,-.165,.581,-.797,.024,.581,.814,.813,.581,.047,.118,.58,-.806,.457,.58,.674,-.257,.58,.773,-.333,.58,-.743,.199,.58,.79,-.507,.579,.639,-.058,.579,-.813,.592,.579,.561,-.085,.579,.811,.801,.579,.155,.364,.578,.73,-.358,.578,.733,-.231,.578,-.783,.091,.578,.811,.816,.578,-.02,.051,.577,-.815,.513,.577,.636,-.192,.577,.794,-.394,.577,-.715,.264,.577,.773,-.125,.576,-.808,.638,.576,.511,-.018,.576,.817,.813,.576,.089,.16,.575,-.802,.424,.575,.699,-.297,.575,.762,-.296,.575,-.763,.159,.575,.803,.814,.574,-.088,-.016,.574,-.819,.565,.574,.593,-.127,.574,.809,.328,.573,.751,-.397,.573,.717,-.192,.573,-.797,.05,.573,.818,.82,.573,.022,-.619,.572,.538,.093,.572,-.815,.482,.572,.664,-.234,.572,.786,-.359,.572,-.738,.225,.572,.789,-.49,.571,.659,-.084,.571,-.817,.614,.571,.545,-.059,.571,.819,.811,.571,.131,.39,.57,.723,-.337,.57,.749,-.258,.57,-.78,.118,.57,.813,.821,.569,-.046,-.574,.569,.589,.026,.569,-.822,.536,.569,.623,-.168,.569,.805,.29,.568,.77,-.152,.568,-.809,.658,.568,.494,.008,.568,.823,.821,.568,.064,.135,.567,-.812,.449,.567,.69,-.275,.567,.777,-.322,.567,-.758,.185,.567,.803,-.042,.566,-.823,.587,.566,.578,-.102,.566,.818,.354,.565,.745,-.376,.565,.734,-.218,.565,-.796,.076,.565,.822,.825,.564,-.004,.068,.564,-.823,.506,.564,.653,-.21,.564,.799,-.385,.564,-.731,.251,.563,.787,-.111,.563,-.819,.635,.563,.529,-.034,.563,.826,.82,.563,.106,.415,.562,.715,-.315,.562,.765,-.284,.562,-.777,.144,.562,.815,.824,.561,-.073,-0,.561,-.828,.559,.561,.61,-.144,.561,.815,.316,.56,.765,-.415,.56,.717,-.178,.56,-.809,.035,.56,.828,.828,.559,.038,.11,.559,-.822,.474,.559,.68,-.252,.559,.79,-.348,.559,-.753,.212,.558,.802,-.069,.558,-.827,.609,.558,.563,-.076,.558,.827,.379,.557,.739,-.355,.557,.751,-.245,.557,-.794,.103,.557,.824,.83,.556,-.031,-.592,.556,.584,.042,.556,-.83,.53,.556,.641,-.186,.556,.81,.278,.555,.784,-.137,.555,-.82,.655,.555,.512,-.008,.555,.832,.828,.554,.081,.153,.554,-.818,.44,.554,.706,-.293,.554,.779,-.31,.554,-.773,.171,.553,.815,.827,.553,-.099,-.543,.553,.632,-.027,.553,-.833,.582,.553,.596,-.119,.553,.825,.343,.552,.76,-.395,.552,.734,-.205,.552,-.808,.061,.552,.832,.834,.551,.012,.085,.551,-.83,.498,.551,.669,-.228,.551,.803,-.374,.551,-.746,.239,.55,.8,-.096,.55,-.83,.631,.55,.547,-.05,.55,.834,.826,.549,.123,.405,.549,.731,-.334,.549,.766,-.272,.549,-.791,.13,.548,.826,.834,.548,-.057,.016,.548,-.836,.553,.548,.627,-.161,.548,.821,.305,.547,.78,-.164,.547,-.821,.676,.547,.495,.019,.547,.837,.836,.546,.055,.128,.546,-.828,.465,.546,.697,-.27,.546,.793,-.337,.546,-.767,.198,.545,.814,.829,.545,-.126,-.053,.545,-.837,.605,.545,.581,-.093,.545,.833,.822,.544,.166,.369,.544,.754,-.374,.544,.751,-.232,.544,-.807,.088,.543,.835,.839,.543,-.015,.059,.543,-.838,.522,.543,.657,-.204,.543,.815,.265,.542,.797,-.122,.542,-.831,.652,.542,.53,-.024,.542,.84,.835,.541,.098,.431,.541,.722,-.311,.541,.781,-.298,.541,-.787,.157,.54,.827,.837,.54,-.084,-.561,.54,.628,-.01,.54,-.842,.576,.54,.614,-.136,.54,.831,.331,.539,.774,-.413,.539,.734,-.191,.539,-.82,.045,.538,.841,.842,.538,.028,.102,.538,-.837,.49,.538,.686,-.246,.538,.806,-.363,.538,-.761,.782,.538,.316,.225,.537,.813,-.08,.537,-.84,.626,.537,.565,-.067,.537,.841,.832,.536,.141,.395,.536,.746,-.352,.536,.767,-.259,.536,-.804,.115,.535,.837,.844,.535,-.041,.033,.535,-.844,.546,.535,.645,-.179,.535,.826,.292,.534,.793,-.15,.534,-.832,.673,.534,.513,.002,.533,.846,.843,.533,.072,.456,.533,.713,-.288,.533,.796,-.325,.533,-.781,.184,.532,.826,.839,.532,-.111,-.037,.532,-.846,.599,.532,.599,-.111,.532,.84,.827,.531,.184,.357,.531,.768,-.392,.531,.751,-.218,.531,-.819,.072,.53,.845,.848,.53,.002,.076,.53,-.845,.515,.53,.674,-.222,.53,.819,.796,.529,.293,.252,.529,.81,-.107,.529,-.842,.648,.529,.548,-.041,.528,.848,.841,.528,.115,.421,.528,.738,-.33,.528,.783,-.286,.528,-.8,.142,.527,.838,.847,.527,-.068,.006,.527,-.85,.57,.527,.631,-.154,.527,.836,.319,.526,.788,-.432,.526,.733,-.177,.526,-.832,.029,.525,.85,.85,.525,.045,.119,.525,-.843,.481,.525,.702,-.264,.525,.809,.783,.524,.334,.211,.524,.825,.84,.524,-.138,-.064,.524,-.849,.621,.524,.583,-.085,.523,.848,.837,.523,.158,.384,.523,.761,-.371,.523,.768,-.245,.523,-.816,.099,.522,.847,.853,.522,-.025,.05,.522,-.852,.539,.522,.661,-.197,.522,.83,.279,.521,.807,-.135,.521,-.843,.669,.521,.531,-.014,.52,.854,.849,.52,.089,.446,.52,.728,-.307,.52,.798,-.313,.52,-.795,.768,.519,.375,.169,.519,.838,.849,.519,-.096,-.021,.519,-.855,.593,.519,.616,-.128,.518,.845,.831,.518,.202,.346,.518,.782,-.411,.518,.751,-.204,.518,-.831,.056,.517,.854,.856,.517,.019,.093,.517,-.851,.506,.517,.691,-.24,.517,.822,-.378,.516,-.768,.798,.516,.311,.239,.516,.823,-.092,.516,-.852,.643,.516,.566,-.058,.515,.855,.847,.515,.133,.41,.515,.753,-.348,.515,.784,-.273,.515,-.813,.127,.514,.848,.856,.514,-.052,.023,.514,-.858,.563,.514,.648,-.172,.513,.841,.823,.513,.245,.306,.513,.802,-.45,.513,.731,-.162,.513,-.843,.689,.513,.512,.013,.512,.859,.857,.512,.062,.472,.512,.718,-.283,.512,.811,.784,.511,.353,.197,.511,.837,.851,.511,-.123,-.048,.511,-.858,.615,.511,.6,-.102,.51,.854,.842,.51,.176,.372,.51,.776,-.389,.51,.767,-.232,.51,-.829,.731,.509,.455,.084,.509,.857,.861,.509,-.009,.067,.509,-.858,.531,.509,.678,-.215,.508,.834,.266,.508,.819,-.119,.508,-.853,.664,.508,.549,-.031,.507,.861,.855,.507,.106,.436,.507,.744,-.325,.507,.799,-.3,.506,-.808,.767,.506,.394,.154,.506,.849,.859,.506,-.08,-.004,.506,-.863,.586,.506,.633,-.146,.505,.85,.835,.505,.22,.333,.505,.796,-.429,.505,.749,-.19,.505,-.842,.709,.504,.493,.04,.504,.863,.863,.504,.036,.111,.504,-.857,.497,.504,.707,-.258,.503,.824,-.366,.503,-.783,.799,.503,.33,.224,.503,.835,-.076,.503,-.861,.638,.503,.584,-.075,.502,.861,.852,.502,.151,.399,.502,.768,-.367,.502,.784,-.259,.501,-.826,.749,.501,.434,.111,.501,.858,.865,.501,-.036,-.19,.5,.845,.825,.5,.263,.293,.5,.815,-.147,.5,-.854,.685,.499,.53,-.004,.499,.867,.863,.499,.08,.462,.499,.734,-.301,.498,.813,-.327,.498,-.803,.784,.498,.371,.182,.498,.848,.861,.498,-.107,-.032,.498,-.867,.609,.498,.618,-.12,.497,.859,.846,.497,.194,.36,.497,.79,-.407,.497,.766,-.217,.496,-.84,.728,.496,.473,.068,.496,.866,.868,.496,.008,.522,.496,.694,-.234,.495,.837,.813,.495,.306,.252,.495,.832,-.103,.495,-.863,.659,.494,.567,-.049,.494,.868,.861,.494,.124,.425,.494,.759,-.343,.493,.799,-.287,.493,-.821,.766,.493,.412,.139,.493,.859,.868,.493,-.063,-.164,.492,.855,.837,.492,.238,.321,.492,.81,-.448,.492,.747,-.175,.491,-.853,.705,.491,.511,.023,.491,.871,.87,.491,.053,.129,.491,-.862,.487,.491,.722,-.277,.49,.826,-.354,.49,-.796,.799,.49,.348,.21,.49,.846,.861,.49,-.135,.631,.489,.601,-.093,.489,.867,.856,.489,.169,.387,.489,.782,-.245,.488,-.838,.746,.488,.452,.095,.488,.868,.873,.488,-.019,.546,.488,.681,-.208,.487,.848,.827,.487,.282,.28,.487,.828,.849,.487,-.206,-.131,.486,-.864,.68,.486,.548,-.021,.486,.874,.869,.486,.098,.451,.486,.749,-.32,.485,.814,-.314,.485,-.816,.783,.485,.39,.167,.485,.858,.87,.485,-.091,.602,.484,.635,-.138,.484,.864,.849,.484,.213,.348,.484,.803,-.426,.483,.765,-.203,.483,-.852,.725,.483,.491,.051,.483,.874,.875,.483,.026,.512,.483,.71,-.252,.482,.839,.814,.482,.324,.238,.482,.843,.861,.482,-.163,.653,.481,.584,-.066,.481,.874,.865,.481,.142,.414,.481,.773,-.362,.48,.799,-.273,.48,-.834,.764,.48,.431,.123,.48,.869,.876,.48,-.047,-.182,.479,.859,.839,.479,.257,.307,.479,.822,-.159,.478,-.864,.701,.478,.529,.006,.478,.878,.876,.478,.07,.477,.478,.738,-.295,.477,.828,.799,.477,.367,.195,.477,.857,.871,.477,-.119,.625,.476,.619,-.111,.476,.872,.859,.476,.187,.375,.476,.796,-.404,.475,.782,-.23,.475,-.849,.744,.475,.47,.079,.475,.876,.88,.475,-.002,.537,.474,.697,-.226,.474,.851,.828,.474,.3,.266,.474,.84,-.115,.473,-.873,.675,.473,.566,-.039,.473,.88,.874,.473,.115,.44,.473,.764,-.338,.472,.814,-.3,.472,-.829,.781,.472,.408,.151,.472,.869,.879,.472,-.075,.594,.471,.652,-.156,.471,.868,.851,.471,.231,.335,.471,.816,-.444,.47,.762,-.187,.47,-.862,.034,.47,.882,.882,.47,.043,.12,.47,-.875,.503,.469,.726,-.27,.469,.841,.814,.469,.343,.223,.469,.855,.871,.469,-.148,.647,.468,.602,-.084,.468,.88,.869,.468,.16,.402,.468,.787,-.381,.467,.798,-.258,.467,-.846,.762,.467,.449,.107,.467,.878,.884,.467,-.03,-.201,.466,.862,.841,.466,.275,.293,.466,.835,-.144,.465,-.873,.696,.465,.547,-.011,.465,.885,.881,.465,.088,.466,.464,.753,-.314,.464,.828,.798,.464,.385,.18,.464,.868,.88,.464,-.103,.617,.463,.636,-.129,.463,.877,.862,.463,.205,.362,.463,.809,-.422,.462,.78,-.216,.462,-.86,.74,.462,.489,.062,.462,.885,.887,.462,.015,.528,.461,.713,-.245,.461,.853,.828,.461,.319,.251,.461,.851,.87,.46,-.176,.669,.46,.584,-.056,.46,.886,.878,.46,.133,.428,.459,.778,-.357,.459,.814,-.286,.459,-.841,.779,.459,.427,.136,.459,.878,.887,.459,-.058,.586,.458,.668,-.174,.458,.872,.853,.458,.25,.321,.458,.829,-.172,.457,-.873,.716,.457,.527,.017,.457,.889,.888,.457,.061,.138,.456,-.879,-.289,.456,.842,-.355,.456,-.816,.813,.456,.362,.208,.456,.866,.881,.455,-.131,.64,.455,.619,-.102,.455,.885,.873,.455,.179,.389,.454,.801,-.399,.454,.797,-.244,.454,-.857,.759,.454,.467,.091,.454,.887,.891,.454,-.013,-.219,.453,.864,.842,.453,.294,.279,.453,.847,.868,.452,-.204,-.127,.452,-.883,.69,.452,.565,-.028,.452,.892,.886,.452,.106,.455,.451,.768,-.333,.451,.828,.796,.451,.404,.164,.451,.878,.889,.45,-.087,.609,.45,.653,-.147,.45,.881,.865,.45,.224,.349,.449,.822,-.441,.449,.777,-.2,.449,-.871,.046,.449,.893,.893,.449,.033,.518,.448,.729,-.264,.448,.854,.828,.448,.337,.236,.448,.863,.88,.447,-.16,.662,.447,.601,-.074,.447,.892,.882,.447,.152,.416,.446,.792,-.375,.446,.812,-.272,.446,-.853,.777,.446,.445,.119,.446,.887,.894,.445,-.041,.577,.445,.685,-.192,.445,.875,.855,.445,.268,.307,.444,.842,-.156,.444,-.882,.711,.444,.545,-0,.444,.896,.893,.444,.078,.481,.443,.756,-.308,.443,.842,.812,.443,.38,.192,.443,.876,.889,.442,-.115,.633,.442,.636,-.12,.442,.889,.875,.442,.197,.376,.441,.815,-.418,.441,.794,-.229,.441,-.868,.755,.441,.486,.074,.441,.895,.898,.44,.005,-.237,.44,.866,.842,.44,.312,.265,.439,.858,.878,.439,-.188,.684,.439,.582,-.046,.439,.897,.89,.439,.124,.443,.438,.782,-.351,.438,.828,.794,.438,.422,.148,.438,.887,.897,.437,-.07,.601,.437,.669,-.165,.437,.884,.866,.437,.242,.335,.436,.835,-.185,.436,-.881,.028,.436,.9,.899,.435,.05,-.282,.435,.855,.827,.435,.356,.221,.434,.873,.889,.434,-.144,.655,.434,.618,-.092,.434,.896,.885,.434,.17,.404,.433,.806,-.394,.433,.811,-.257,.433,-.864,.773,.433,.463,.103,.433,.896,.901,.432,-.024,.568,.432,.701,-.211,.432,.877,.855,.432,.287,.293,.431,.853,.876,.431,-.217,-.14,.431,-.891,.705,.431,.563,-.018,.431,.902,.897,.43,.097,-.326,.43,.842,-.328,.43,-.841,.81,.43,.399,.177,.429,.886,.898,.429,-.098,.624,.429,.653,-.138,.429,.893,.877,.429,.216,-.436,.428,.792,-.213,.428,-.878,.751,.428,.504,.057,.428,.902,.904,.427,.022,-.256,.427,.867,.842,.427,.331,.249,.426,.869,.888,.426,-.173,.677,.426,.6,-.064,.426,.903,.894,.425,.143,-.37,.425,.826,.791,.425,.441,.131,.424,.896,.904,.424,-.053,.592,.424,.686,-.184,.424,.887,.868,.424,.261,.321,.423,.847,-.477,.423,.77,-.168,.423,-.89,.011,.423,.906,.904,.422,.068,-.301,.422,.855,.826,.422,.375,.205,.421,.883,.898,.421,-.127,.647,.421,.635,-.11,.421,.901,.888,.42,.189,-.413,.42,.808,-.242,.42,-.875,.769,.42,.482,.086,.419,.904,.908,.419,-.006,-.23,.419,.879,.855,.419,.306,.278,.418,.865,.886,.418,-.201,.699,.418,.581,-.036,.418,.908,.901,.417,.115,-.345,.417,.841,.808,.417,.417,.16,.416,.895,.906,.416,-.081,.616,.416,.669,-.156,.416,.896,.879,.415,.234,.349,.415,.84,-.197,.415,-.888,.746,.415,.522,.04,.414,.909,.909,.414,.04,.522,.414,.746,-.275,.414,.868,.841,.414,.35,.234,.413,.88,.897,.413,-.156,.67,.413,.617,-.082,.413,.907,.897,.412,.161,-.388,.412,.824,-.27,.412,-.87,.787,.412,.459,.115,.411,.904,.911,.411,-.035,.582,.411,.702,-.203,.411,.889,.868,.41,.28,.306,.41,.859,.883,.41,-.23,-.152,.41,-.899,-.007,.409,.912,.908,.409,.087,-.32,.409,.855,.824,.409,.393,.189,.408,.893,.906,.408,-.11,.639,.408,.652,-.129,.408,.904,.889,.407,.207,-.226,.407,-.885,.765,.407,.5,.069,.406,.911,.914,.406,.011,.547,.406,.732,-.248,.406,.88,.855,.405,.324,.263,.405,.876,.895,.405,-.185,.692,.405,.598,-.054,.404,.913,.905,.404,.133,-.364,.404,.839,.805,.404,.436,.144,.403,.904,.913,.403,-.064,.606,.403,.686,-.175,.403,.899,.88,.402,.253,.335,.402,.852,-.473,.402,.784,-.181,.402,-.898,.022,.401,.916,.914,.401,.058,.51,.401,.761,-.294,.401,.868,.839,.4,.368,.218,.4,.89,.906,.4,-.14,.662,.4,.634,-.1,.399,.911,.899,.399,.18,-.407,.399,.822,-.255,.399,-.881,.783,.399,.477,.098,.398,.912,.917,.398,-.018,.572,.398,.717,-.221,.398,.891,.868,.397,.298,.291,.397,.87,.893,.397,-.214,-.135,.397,-.908,.713,.397,.578,-.025,.396,.918,.912,.396,.105,-.338,.396,.854,.821,.395,.412,.173,.395,.902,.914,.395,-.093,.63,.395,.669,-.147,.394,.907,.891,.394,.226,-.21,.394,-.895,.76,.394,.518,.051,.393,.918,.919,.393,.029,.536,.393,.747,-.267,.393,.88,.853,.392,.343,.247,.392,.886,.904,.392,-.169,.684,.392,.615,-.072,.391,.917,.908,.391,.152,-.382,.391,.837,.801,.39,.454,.127,.39,.912,.92,.39,-.047,.597,.39,.702,-.194,.389,.9,.88,.389,.272,.32,.389,.864,.889,.389,-.243,-.165,.389,-.907,.004,.388,.922,.918,.388,.076,.156,.388,-.908,.498,.388,.776,-.312,.388,.867,.837,.387,.387,.202,.387,.9,.914,.387,-.123,.653,.387,.651,-.119,.386,.915,.901,.386,.198,-.239,.386,-.891,.778,.385,.496,.08,.385,.919,.923,.385,0,.561,.385,.733,-.24,.384,.891,.867,.384,.317,.276,.384,.881,.902,.384,-.198,.706,.384,.595,-.043,.383,.923,.915,.383,.124,-.357,.383,.852,.818,.382,.43,.156,.382,.911,.921,.382,-.076,.621,.382,.685,-.166,.381,.909,.892,.381,.245,-.194,.381,-.904,.754,.38,.536,.033,.38,.924,.924,.38,.048,.524,.38,.762,-.286,.379,.88,.852,.379,.362,.231,.379,.896,.913,.379,-.152,.676,.379,.632,-.09,.378,.921,.91,.378,.171,-.866,.378,-.326,.796,.377,.472,.11,.377,.92,.926,.377,-.029,.586,.377,.717,-.213,.376,.902,.88,.376,.291,.305,.376,.875,.898,.376,-.227,-.148,.376,-.915,.922,.375,.095,.175,.375,-.91,.486,.375,.79,-.331,.374,.866,.834,.374,.406,.185,.374,.909,.922,.374,-.105,.644,.374,.667,-.138,.373,.917,.902,.373,.217,-.223,.372,-.901,.773,.372,.514,.063,.372,.926,.928,.372,.018,.55,.372,.748,-.259,.371,.892,.866,.371,.336,.26,.371,.891,.911,.371,-.181,.698,.37,.613,-.061,.37,.927,.918,.37,.142,.814,.369,.449,.139,.369,.919,.928,.369,-.058,.611,.369,.701,-.185,.368,.911,.892,.368,.264,.894,.368,-.256,-.177,.367,-.913,.747,.367,.554,.928,.367,.066,.512,.367,.777,.849,.366,.38,.215,.366,.906,.921,.366,-.135,.667,.365,.649,-.109,.365,.925,.912,.365,.189,.792,.364,.491,.092,.364,.927,.931,.364,-.011,.575,.364,.733,-.231,.363,.903,.879,.363,.309,.289,.363,.886,.908,.363,-.211,-.131,.362,-.923,.72,.362,.592,.925,.362,.114,.194,.362,-.912,.83,.361,.424,.169,.361,.917,.929,.361,-.088,.635,.36,.684,-.156,.36,.92,.903,.36,.236,-.207,.359,-.91,.767,.359,.532,.933,.359,.037,.538,.359,.763,-.278,.358,.891,.864,.358,.355,.244,.358,.901,.919,.358,-.164,.69,.357,.63,-.08,.357,.931,.92,.357,.161,.809,.356,.467,.122,.356,.927,.934,.356,-.04,.041,.356,-.934,.6,.355,.717,-.203,.355,.912,.891,.355,.282,.904,.355,-.24,-.16,.354,-.921,.931,.354,.085,.5,.354,.791,-.324,.353,.878,.846,.353,.399,.198,.353,.914,.928,.353,-.117,.658,.352,.665,-.128,.352,.927,.913,.352,.208,-.236,.351,-.906,.786,.351,.509,.075,.351,.933,.936,.351,.007,.564,.35,.748,-.25,.35,.903,.877,.35,.328,.273,.35,.896,.917,.35,-.194,.712,.349,.609,-.051,.349,.936,.928,.349,.132,.213,.349,-.913,.826,.348,.443,.152,.348,.925,.935,.348,-.07,.012,.347,-.938,.625,.347,.699,-.175,.347,.921,.903,.347,.255,-.19,.346,-.919,.761,.346,.549,.937,.346,.055,.526,.345,.777,.861,.345,.373,.228,.345,.911,.927,.345,-.147,.681,.344,.646,-.099,.344,.934,.922,.344,.18,.804,.343,.485,.104,.343,.934,.939,.343,-.022,.589,.342,.732,-.222,.342,.913,.89,.342,.301,.913,.341,-.224,-.143,.341,-.929,.934,.341,.103,.843,.34,.418,.181,.34,.923,.935,.34,-.1,.648,.339,.682,-.146,.339,.929,.913,.339,.227,.306,.339,-.89,-.219,.338,-.915,.78,.338,.527,.941,.338,.026,.552,.337,.762,.875,.337,.347,.257,.337,.906,.925,.336,-.177,.703,.336,.626,-.069,.336,.939,.93,.336,.151,.822,.335,.461,.134,.335,.933,.941,.335,-.052,.03,.334,-.942,.614,.334,.715,-.194,.334,.922,.902,.334,.274,.908,.333,-.253,-.173,.333,-.927,.753,.333,.567,.94,.333,.074,.513,.332,.791,-.316,.332,.889,.858,.332,.392,.211,.332,.92,.935,.331,-.13,.672,.331,.663,-.117,.331,.936,.923,.331,.199,.799,.33,.503,.086,.33,.94,.944,.33,-.004,.578,.329,.747,-.241,.329,.913,.888,.329,.32,.922,.328,-.207,-.125,.328,-.936,.937,.328,.122,.838,.327,.436,.164,.327,.931,.942,.326,-.082,.001,.326,-.945,.638,.326,.697,-.165,.326,.931,.913,.326,.246,.325,.326,-.888,-.202,.325,-.924,.773,.325,.544,.945,.325,.044,.54,.324,.777,.873,.324,.366,.241,.324,.915,.933,.323,-.16,.694,.323,.643,-.088,.323,.942,.931,.323,.17,.817,.322,.479,.116,.322,.94,.946,.321,-.034,.603,.321,.73,-.213,.321,.923,.901,.321,.293,.917,.32,-.236,-.155,.32,-.935,.943,.32,.093,.854,.319,.411,.194,.319,.928,.941,.318,-.112,.662,.318,.679,-.136,.318,.938,.923,.318,.218,.298,.317,-.9,.792,.317,.521,.949,.316,.015,.566,.316,.762,-.26,.316,.912,.886,.316,.339,.27,.315,.91,.93,.315,-.19,-.108,.315,-.943,.939,.315,.141,.834,.314,.455,.146,.314,.938,.947,.313,-.064,.019,.313,-.95,.627,.313,.713,-.184,.313,.932,.912,.313,.265,-.493,.312,.812,-.185,.312,-.932,.766,.312,.562,.948,.311,.063,.527,.311,.791,.869,.311,.385,.224,.31,.924,.94,.31,-.142,-.059,.31,-.949,.685,.31,.66,-.107,.31,.945,.932,.31,.189,.811,.309,.497,.951,.308,-.015,.591,.308,.745,-.232,.308,.923,.899,.308,.312,.926,.307,-.219,-.138,.307,-.942,.945,.306,.112,.85,.306,.429,.177,.305,.936,.948,.305,-.094,-.011,.305,-.952,.651,.305,.695,-.155,.305,.94,.923,.305,.237,.786,.304,.539,.952,.303,.033,.553,.303,.776,.883,.303,.358,.253,.302,.919,.938,.302,-.172,-.09,.302,-.949,.707,.302,.639,-.077,.302,.95,.94,.301,.16,.828,.301,.473,.129,.3,.945,.953,.3,-.046,.616,.3,.728,-.203,.3,.932,.911,.3,.284,.921,.299,-.249,-.168,.299,-.939,.758,.299,.579,.951,.298,.082,.865,.298,.403,.207,.297,.932,.947,.297,-.124,-.041,.297,-.954,.675,.297,.676,-.126,.297,.947,.932,.296,.208,.804,.296,.515,.955,.295,.003,.579,.295,.76,-.251,.295,.922,.897,.295,.331,.934,.294,-.202,-.12,.294,-.948,.947,.293,.131,.845,.293,.448,.159,.292,.943,.953,.292,-.076,.008,.292,-.956,.64,.292,.71,-.174,.292,.941,.922,.291,.256,-.486,.291,.824,.778,.291,.557,.956,.29,.052,.88,.29,.377,.236,.289,.928,.945,.289,-.154,-.071,.289,-.955,.697,.289,.656,-.096,.289,.953,.941,.288,.179,.822,.288,.491,.958,.287,-.027,.604,.287,.743,-.222,.287,.932,.909,.286,.303,.93,.286,-.232,.75,.286,.597,.953,.285,.101,.861,.285,.422,.189,.284,.94,.953,.284,-.106,-.022,.284,-.959,.664,.284,.692,-.145,.284,.948,.932,.283,.227,.797,.283,.533,.959,.282,.022,-.27,.282,.921,.894,.281,.35,.266,.281,.922,.942,.281,-.185,-.102,.281,-.954,.948,.28,.15,.84,.28,.466,.959,.279,-.057,.629,.279,.726,-.193,.279,.941,.92,.278,.275,.924,.278,-.262,-.504,.278,.818,.77,.278,.574,.958,.277,.071,.876,.276,.395,.219,.276,.936,.951,.276,-.137,-.053,.276,-.96,.687,.276,.672,.941,.275,.198,.816,.275,.509,.962,.274,-.008,.076,.274,-.959,.592,.274,.758,-.242,.274,.931,.906,.273,.322,.938,.273,-.215,.955,.272,.12,.856,.271,.44,.171,.271,.947,.959,.271,-.088,-.004,.271,-.963,.653,.271,.707,-.164,.27,.949,.931,.27,.246,.79,.27,.551,.962,.269,.041,-.289,.269,.919,.89,.268,.368,.249,.268,.931,.949,.268,-.167,.949,.267,.169,.833,.266,.484,.963,.266,-.039,.045,.266,-.963,.617,.266,.741,-.213,.265,.94,.918,.265,.294,.933,.265,-.245,.762,.265,.591,.96,.264,.09,.871,.263,.414,.202,.263,.943,.958,.263,-.118,-.034,.263,-.964,.677,.263,.688,-.134,.262,.956,.94,.262,.217,.809,.261,.527,.965,.261,.01,.095,.261,-.961,-.261,.26,.93,.903,.26,.341,.945,.26,-.197,.956,.259,.139,.85,.258,.459,.964,.258,-.069,.015,.258,-.966,.642,.258,.723,-.183,.257,.949,.929,.257,.265,.927,.257,-.275,-.498,.257,.829,.782,.256,.568,.965,.256,.06,-.308,.255,.916,.886,.255,.387,.232,.255,.939,.955,.255,-.149,.7,.255,.668,.949,.254,.188,.827,.253,.502,.967,.253,-.02,.064,.253,-.965,-.232,.252,.94,.916,.252,.313,.941,.252,-.227,.753,.251,.608,.962,.251,.109,.866,.25,.432,.184,.25,.951,.963,.25,-.1,-.015,.25,-.968,.665,.25,.704,-.153,.249,.956,.939,.249,.236,.801,.248,.544,.968,.248,.029,.114,.248,-.962,-.28,.247,.928,.9,.247,.36,.952,.247,-.179,.956,.246,.158,.844,.245,.477,.968,.245,-.051,.034,.245,-.969,-.202,.244,.948,.927,.244,.284,.935,.244,-.258,.773,.243,.585,.967,.243,.079,.881,.242,.406,.214,.242,.946,.962,.242,-.131,.689,.241,.684,.948,.241,.207,.82,.24,.52,.971,.24,-.001,.084,.24,-.967,-.251,.239,.938,.913,.239,.332,.948,.239,-.21,.743,.238,.625,.963,.238,.128,.861,.237,.451,.968,.237,-.082,-.173,.236,.956,.938,.236,.256,.793,.235,.562,.971,.235,.048,-.299,.234,.925,.896,.234,.379,.245,.234,.941,.959,.234,-.161,.956,.233,.177,.837,.232,.495,.972,.232,-.032,.053,.232,-.971,-.222,.231,.947,.924,.231,.304,.943,.231,-.24,.764,.23,.602,.968,.23,.098,.876,.229,.424,.196,.229,.953,.967,.229,-.112,.947,.228,.226,.812,.227,.538,.974,.227,.018,.103,.227,-.969,-.27,.226,.936,.909,.226,.351,.955,.226,-.192,.733,.225,.641,.963,.225,.147,.854,.224,.469,.973,.224,-.063,-.192,.223,.956,.935,.223,.275,.937,.222,-.27,-.508,.222,.832,.784,.222,.579,.973,.222,.067,-.318,.221,.922,.891,.221,.397,.227,.221,.949,.965,.221,-.143,.701,.22,.679,.956,.22,.197,.83,.219,.513,.976,.219,-.013,.072,.218,-.973,-.241,.218,.946,.921,.218,.322,.95,.217,-.222,-.551,.217,.806,.755,.217,.619,.969,.217,.117,.87,.216,.443,.178,.216,.96,.972,.216,-.094,-.162,.215,.963,.945,.215,.245,.804,.214,.555,.976,.214,.037,-.289,.213,.933,.905,.213,.37,.962,.212,-.174,.723,.212,.657,.963,.212,.167,.848,.211,.487,.977,.211,-.044,.933,.21,.294,.945,.209,-.253,.974,.209,.087,.885,.208,.416,.209,.208,.956,.97,.207,-.125,.954,.207,.216,.299,.207,-.932,.822,.206,.53,.979,.206,.006,.092,.205,-.974,-.26,.205,.944,.917,.205,.341,.957,.204,-.204,.745,.204,.635,.969,.204,.136,.864,.203,.461,.976,.202,-.075,.943,.202,.265,.795,.201,.572,.978,.201,.056,-.308,.2,.93,.9,.2,.388,.239,.2,.95,.968,.199,-.155,.962,.199,.186,.84,.198,.505,.98,.197,-.025,.616,.197,.763,-.23,.197,.953,.929,.197,.313,.952,.196,-.235,.766,.196,.613,.975,.196,.106,.88,.195,.434,.191,.195,.962,.975,.194,-.106,-.151,.194,.969,.952,.194,.235,.814,.193,.548,.981,.192,.025,-.279,.192,.941,.913,.192,.36,.964,.191,-.186,.734,.191,.652,.969,.191,.156,.857,.19,.479,.98,.189,-.056,.641,.189,.744,.94,.189,.284,.786,.188,.589,.979,.187,.075,.894,.187,.407,.221,.186,.957,.973,.186,-.137,.961,.186,.205,.289,.185,-.939,.832,.185,.523,.983,.184,-.006,.08,.184,-.98,-.25,.184,.951,.925,.184,.332,.959,.183,-.217,.756,.183,.629,.975,.182,.125,.873,.182,.452,.98,.181,-.087,.665,.181,.724,.95,.181,.254,.336,.18,-.924,.805,.18,.565,.983,.179,.044,.908,.179,.379,.97,.178,-.168,.723,.178,.667,.968,.177,.175,.259,.177,-.949,.85,.177,.497,.984,.176,-.037,.628,.176,.758,.937,.176,.303,.384,.175,-.907,-.536,.175,.826,.776,.175,.606,.98,.174,.095,.888,.174,.425,.203,.173,.964,.978,.173,-.118,.689,.173,.704,.959,.172,.225,.824,.172,.54,.985,.171,.013,.099,.171,-.98,-.269,.171,.948,.921,.171,.351,.43,.17,-.887,.965,.17,-.199,.745,.17,.645,.975,.169,.145,.866,.169,.47,.983,.168,-.068,.652,.168,.739,.947,.167,.273,.355,.167,-.92,.796,.167,.582,.984,.166,.064,.903,.166,.397,.475,.165,-.864,.234,.165,.958,.975,.165,-.149,.712,.165,.683,.967,.164,.194,.278,.164,-.946,.842,.164,.514,.986,.163,-.018,.933,.162,.322,.402,.162,-.901,.766,.162,.622,.98,.161,.114,.199,.161,-.967,.882,.161,.443,.982,.16,-.099,.676,.16,.719,-.159,.16,.974,.957,.159,.244,.326,.159,-.932,.815,.159,.557,.987,.158,.033,.119,.158,-.98,.916,.157,.369,.448,.157,-.88,.971,.157,-.18,.734,.157,.661,.974,.156,.164,.249,.156,-.956,.859,.156,.488,.987,.155,-.049,.639,.155,.753,.944,.154,.293,.374,.154,-.915,.786,.154,.599,.985,.153,.083,.169,.153,-.974,.897,.152,.416,.215,.152,.965,.98,.152,-.13,.7,.152,.698,.965,.151,.214,.297,.151,-.943,.833,.151,.532,.989,.15,.001,.928,.149,.341,.42,.149,-.895,.966,.149,-.211,-.57,.149,.808,.755,.149,.638,.98,.148,.133,.219,.148,-.965,.875,.147,.461,.166,.147,.975,.986,.147,-.08,.664,.147,.734,.954,.146,.263,.345,.146,-.927,.806,.146,.574,.988,.145,.052,.138,.145,-.98,.91,.144,.388,.466,.144,-.873,.976,.144,-.161,.722,.144,.677,.973,.143,.183,.268,.143,-.953,.851,.142,.506,.989,.142,-.03,.94,.141,.311,.392,.141,-.909,-.545,.141,.827,.776,.141,.615,.985,.14,.102,.89,.139,.434,.984,.139,-.111,.687,.139,.713,.963,.138,.233,.316,.138,-.939,.824,.137,.549,.99,.137,.021,.923,.136,.359,.439,.136,-.888,.972,.136,-.192,-.587,.136,.798,.744,.136,.654,.979,.135,.153,.238,.135,-.962,.867,.134,.479,.147,.134,.98,.989,.134,-.061,.65,.134,.748,.95,.133,.282,.364,.133,-.922,.796,.132,.591,.989,.132,.071,.158,.132,-.979,.904,.131,.406,.484,.131,-.865,.981,.131,-.143,.71,.131,.692,.971,.13,.203,.287,.13,-.949,.842,.129,.523,.992,.129,-.01,.935,.128,.33,.411,.128,-.903,-.562,.128,.817,.765,.127,.631,.984,.127,.122,.883,.126,.452,.988,.126,-.092,.674,.126,.728,-.167,.125,.978,.96,.125,.252,.335,.125,-.934,.815,.124,.566,.991,.124,.04,.918,.123,.378,.457,.123,-.881,.977,.123,-.174,.732,.122,.67,.978,.122,.172,.257,.122,-.959,.859,.121,.497,.992,.121,-.042,.946,.12,.301,.383,.12,-.916,.785,.119,.607,.989,.119,.091,.898,.118,.425,.501,.118,-.857,.985,.118,-.124,.698,.117,.707,.968,.117,.222,.306,.117,-.945,.833,.116,.541,.993,.116,.009,.93,.115,.349,.429,.115,-.896,.754,.114,.647,.983,.114,.141,.227,.114,-.967,.875,.113,.47,.16,.113,.981,.991,.113,-.073,.661,.112,.742,-.187,.112,.976,.956,.112,.271,.354,.112,-.929,.805,.111,.583,.911,.11,.396,.475,.11,-.873,.982,.11,-.155,.72,.109,.685,.975,.109,.191,.276,.109,-.955,-.438,.108,.892,.851,.108,.514,.994,.108,-.022,.941,.107,.32,.401,.107,-.91,.775,.106,.623,.988,.106,.11,.891,.105,.443,.519,.105,-.848,.989,.105,-.105,.685,.104,.721,.965,.104,.241,.325,.104,-.94,.824,.103,.558,.924,.102,.368,.447,.102,-.889,.742,.101,.663,.982,.101,.161,.246,.101,-.964,.867,.1,.488,.562,.1,-.821,.994,.1,-.054,-.206,.099,.974,.952,.099,.29,.372,.099,-.923,.795,.098,.599,.905,.097,.415,.492,.097,-.865,.986,.097,-.136,.708,.096,.7,.973,.096,.211,.295,.096,-.951,-.456,.095,.885,.842,.095,.532,.936,.094,.339,.419,.094,-.903,.763,.093,.639,.987,.093,.13,.883,.092,.461,.536,.092,-.839,.992,.092,-.085,.671,.091,.735,.961,.091,.26,.343,.091,-.935,.814,.09,.574,.918,.089,.386,.465,.089,-.881,.73,.088,.678,.98,.088,.18,.265,.088,-.96,-.428,.087,.899,.859,.087,.505,.578,.087,-.811,.996,.087,-.035,-.225,.086,.971,.947,.086,.309,.391,.086,-.917,.784,.085,.615,.992,.085,.099,.898,.084,.433,.51,.084,-.856,.99,.083,-.117,.695,.083,.714,.97,.083,.23,.314,.083,-.946,-.474,.082,.877,.832,.082,.549,.931,.081,.357,.437,.081,-.896,.752,.08,.655,.986,.08,.149,.235,.079,-.969,.875,.079,.478,.553,.079,-.83,-.195,.078,.978,.957,.078,.279,.362,.078,-.929,.803,.077,.591,.911,.076,.404,.483,.076,-.873,.717,.075,.693,-.113,.075,.991,.977,.075,.199,.284,.074,-.956,-.446,.074,.892,.849,.074,.522,.595,.074,-.801,.942,.073,.328,.409,.073,-.91,.772,.072,.631,.89,.071,.451,.527,.071,-.847,.681,.07,.729,.966,.07,.249,.333,.069,-.941,.822,.069,.565,.924,.068,.376,.455,.068,-.888,.739,.067,.67,.983,.067,.168,.254,.066,-.965,-.418,.066,.906,.866,.066,.496,.569,.066,-.819,-.214,.065,.975,.952,.065,.298,.38,.064,-.923,.792,.064,.607,.904,.063,.423,.5,.063,-.864,.704,.062,.707,-.133,.062,.989,.974,.062,.219,.303,.061,-.951,.84,.061,.539,.611,.061,-.789,.936,.06,.347,.427,.059,-.902,.761,.059,.647,.223,.058,-.973,.882,.058,.468,.544,.058,-.837,.962,.057,.268,.351,.056,-.935,.811,.056,.582,.918,.055,.394,.473,.054,-.88,.727,.054,.685,.981,.053,.188,.273,.053,-.961,-.436,.053,.898,.857,.053,.513,.586,.053,-.809,-.233,.052,.971,.947,.052,.317,.399,.051,-.916,.781,.051,.623,.896,.05,.44,.517,.049,-.854,.691,.049,.721,.97,.048,.238,.322,.048,-.946,.83,.048,.556,.626,.048,-.778,.93,.047,.365,.445,.046,-.894,.748,.046,.662,.242,.045,-.969,-.408,.045,.912,.873,.045,.486,.56,.044,-.827,.957,.043,.287,.37,.043,-.928,.8,.043,.598,.91,.042,.412,.49,.041,-.871,.714,.041,.699,.978,.04,.207,.292,.04,-.956,-.454,.04,.89,.847,.04,.53,.602,.039,-.798,.941,.038,.336,.417,.038,-.908,.769,.038,.638,.212,.037,-.977,-.379,.037,.925,.888,.037,.458,.534,.036,-.845,-.171,.036,.985,.966,.035,.257,.34,.035,-.94,.819,.035,.572,.923,.033,.383,.462,.033,-.886,-.61,.033,.792,.736,.033,.677,.984,.032,.176,.261,.032,-.965,-.425,.032,.904,.864,.032,.503,.577,.031,-.816,.952,.03,.306,.388,.03,-.921,.789,.03,.614,-.349,.029,.937,.902,.028,.43,.507,.028,-.861,.974,.027,.226,.31,.027,-.95,-.471,.027,.882,.618,.026,-.786,.935,.025,.354,.434,.025,-.9,.757,.025,.653,.231,.024,-.973,-.397,.024,.918,.879,.023,.476,.551,.023,-.834,-.191,.022,.981,.961,.022,.276,.359,.022,-.933,-.516,.022,.857,.808,.022,.589,.916,.02,.401,.48,.02,-.877,.722,.02,.691,.981,.019,.195,.28,.019,-.96,-.443,.019,.896,.854,.018,.52,.593,.018,-.805,.946,.017,.324,.406,.017,-.914,.777,.017,.629,.2,.016,-.98,-.368,.016,.93,.894,.015,.448,.524,.015,-.852,-.159,.014,.987,.969,.014,.245,.329,.014,-.944,.826,.013,.563,.633,.013,-.774,.928,.012,.372,.452,.012,-.892,.744,.012,.668,.986,.011,.164,.25,.011,-.968,-.415,.011,.91,.87,.01,.493,.567,.01,-.824,-.21,.009,.978,.956,.009,.294,.377,.009,-.926,-.532,.009,.846,.797,.008,.604,-.338,.007,.941,.908,.007,.419,.497,.007,-.868,.977,.006,.214,.299,.006,-.954,-.461,.006,.888,.844,.005,.537,.608,.005,-.794,.939,.004,.343,.424,.004,-.906,.765,.003,.644,.219,.003,-.976,-.386,.002,.923,.885,.002,.465,.541,.002,-.841,-.179,.001,.984,.965,.001,.264,.347,.001,-.938,.815,0,.579,.921,-.001,.39,.469,-.001,-.883,-.616,-.001,.788,.983,-.002,.184,.269,-.002,-.963,-.432,-.003,.902,.86,-.003,.51,.583,-.003,-.813,-.229,-.004,.973,.95,-.004,.313,.395,-.004,-.919,.785,-.005,.62,.188,-.005,-.982,-.357,-.006,.934,.9,-.006,.437,.514,-.006,-.858,-.655,-.006,.755,-.027,-.007,-1,-.148,-.007,.989,.972,-.007,.233,.318,-.007,-.948,.624,-.008,-.782,.933,-.009,.361,.441,-.009,-.897,.752,-.01,.659,.238,-.01,-.971,-.404,-.011,.915,.876,-.011,.482,.557,-.011,-.831,-.198,-.012,.98,.959,-.012,.283,.366,-.012,-.931,.804,-.013,.595,.913,-.014,.408,.486,-.014,-.874,.979,-.015,.203,.287,-.015,-.958,-.45,-.016,.893,.599,-.016,-.801,.943,-.017,.331,.413,-.017,-.911,.772,-.018,.635,.207,-.018,-.978,-.375,-.019,.927,.891,-.019,.454,.53,-.019,-.848,-.67,-.02,.742,.967,-.02,.252,.336,-.02,-.942,-.495,-.021,.869,.822,-.021,.569,.639,-.021,-.769,.925,-.022,.379,.459,-.022,-.888,.985,-.023,.172,.257,-.023,-.966,-.421,-.024,.907,.866,-.024,.499,.573,-.024,-.819,-.217,-.025,.976,.953,-.025,.301,.384,-.025,-.923,.792,-.026,.61,.677,-.026,-.736,.176,-.027,-.984,-.345,-.027,.938,.904,-.027,.426,.503,-.027,-.864,.975,-.028,.222,.306,-.028,-.952,.614,-.029,-.789,-.742,-.03,.67,-.266,-.03,.963,.936,-.03,.35,.43,-.03,-.902,.76,-.031,.65,.226,-.032,-.974,-.392,-.032,.919,.881,-.032,.471,.547,-.032,-.837,-.684,-.033,.729,.962,-.033,.271,.354,-.033,-.935,-.512,-.034,.859,.811,-.034,.585,.653,-.034,-.756,.917,-.035,.397,.476,-.035,-.879,.981,-.036,.191,.276,-.037,-.961,-.439,-.037,.898,.856,-.037,.516,.589,-.037,-.808,-.236,-.038,.971,.947,-.038,.32,.401,-.038,-.915,.78,-.039,.625,.691,-.039,-.722,.195,-.04,-.98,-.363,-.04,.931,.896,-.04,.443,.52,-.04,-.853,.97,-.041,.241,.324,-.042,-.945,.828,-.042,.559,.629,-.042,-.776,-.754,-.043,.655,.929,-.043,.368,.447,-.043,-.893,.727,-.044,-.686,.245,-.045,-.968,-.41,-.045,.911,.872,-.045,.488,.563,-.045,-.826,-.698,-.046,.715,-.205,-.046,.978,.956,-.046,.29,.372,-.047,-.927,-.528,-.047,.848,.799,-.047,.6,.668,-.047,-.743,.909,-.048,.415,.492,-.048,-.869,-.636,-.049,.77,.761,-.049,-.647,.977,-.049,.21,.294,-.05,-.954,.845,-.05,.532,.604,-.05,-.796,-.733,-.051,.678,-.255,-.051,.966,.94,-.051,.338,.419,-.052,-.907,.767,-.052,.64,.704,-.052,-.708,.214,-.053,-.975,-.381,-.053,.923,.886,-.053,.46,.536,-.053,-.843,.964,-.054,.259,.343,-.055,-.938,-.501,-.055,.864,.817,-.055,.574,.643,-.055,-.763,-.767,-.056,.64,.921,-.056,.385,.465,-.057,-.884,.739,-.057,-.671,.264,-.058,-.963,-.428,-.058,.902,.861,-.058,.505,.578,-.058,-.814,-.224,-.059,.973,.95,-.059,.308,.39,-.06,-.919,.786,-.06,.615,.681,-.06,-.729,-.798,-.061,.6,.183,-.061,-.981,.9,-.061,.432,.509,-.062,-.859,-.651,-.062,.757,.773,-.062,-.632,.972,-.063,.229,.313,-.063,-.948,.834,-.063,.548,.619,-.063,-.783,-.746,-.064,.663,.932,-.064,.356,.436,-.065,-.898,.718,-.065,-.693,.233,-.066,-.97,.876,-.066,.477,.552,-.067,-.831,.958,-.068,.278,.36,-.068,-.93,.805,-.068,.59,.658,-.068,-.75,-.778,-.069,.624,.913,-.069,.403,.481,-.07,-.874,.752,-.07,-.656,.978,-.071,.198,.282,-.071,-.957,.851,-.071,.521,.593,-.072,-.802,-.724,-.072,.686,-.243,-.072,.967,.943,-.073,.326,.407,-.073,-.91,.773,-.073,.63,.695,-.073,-.715,-.809,-.074,.583,.202,-.074,-.977,.89,-.074,.449,.525,-.075,-.848,.784,-.075,-.616,.966,-.076,.247,-.879,-.076,.47,.331,-.076,-.941,.823,-.076,.564,.633,-.077,-.77,-.758,-.077,.648,.924,-.078,.374,.453,-.078,-.888,.73,-.078,-.679,.252,-.079,-.965,.567,-.08,-.82,.952,-.081,.296,.378,-.081,-.922,.792,-.081,.605,.672,-.082,-.736,-.79,-.082,.608,.171,-.082,-.982,.904,-.083,.42,.498,-.083,-.863,.764,-.083,-.64,.973,-.084,.216,.301,-.084,-.95,.839,-.084,.537,.608,-.085,-.789,-.736,-.085,.671,-.261,-.085,.962,.935,-.086,.344,.425,-.086,-.901,.708,-.087,-.701,-.819,-.087,.567,.221,-.087,-.971,.881,-.088,.466,.541,-.088,-.836,.795,-.088,-.6,.96,-.089,.266,.349,-.089,-.933,.81,-.089,.579,.648,-.09,-.757,-.769,-.09,.632,.916,-.091,.391,.47,-.091,-.878,.743,-.092,-.664,.27,-.092,-.958,.855,-.093,.51,.583,-.093,-.807,.945,-.094,.314,.396,-.094,-.914,.78,-.094,.619,.685,-.095,-.722,-.8,-.095,.592,.19,-.095,-.977,.894,-.096,.437,.514,-.096,-.853,.775,-.097,-.624,.967,-.097,.235,-.872,-.097,.48,.319,-.097,-.943,.828,-.098,.553,.623,-.098,-.776,-.748,-.098,.656,.927,-.099,.362,.442,-.099,-.892,.721,-.1,-.686,-.829,-.1,.55,.24,-.1,-.966,.87,-.101,.482,.556,-.101,-.825,.806,-.102,-.584,.953,-.102,.284,.366,-.102,-.925,.798,-.103,.594,.661,-.103,-.743,-.781,-.103,.616,.159,-.103,-.982,.907,-.104,.409,.486,-.104,-.868,.754,-.105,-.648,-.856,-.105,.507,.289,-.105,-.952,.844,-.106,.526,.598,-.106,-.795,.937,-.107,.332,.413,-.107,-.904,.766,-.108,.633,.698,-.108,-.708,-.811,-.108,.575,.209,-.108,-.972,.884,-.109,.454,.53,-.109,-.841,.786,-.11,-.608,.961,-.11,.254,.337,-.11,-.935,.816,-.111,.568,.637,-.111,-.763,-.76,-.111,.64,-.298,-.112,.948,.918,-.112,.379,.458,-.112,-.882,.733,-.113,-.671,-.838,-.113,.533,.258,-.113,-.959,.572,-.114,-.813,.946,-.115,.302,.384,-.115,-.916,.785,-.116,.608,.675,-.116,-.729,-.791,-.116,.6,.178,-.116,-.977,.897,-.117,.426,.502,-.117,-.857,.766,-.118,-.632,.968,-.118,.223,.307,-.118,-.944,.832,-.119,.541,.612,-.119,-.782,.929,-.12,.35,.43,-.12,-.895,.711,-.121,-.693,-.82,-.121,.559,.228,-.121,-.966,-.392,-.122,.912,.874,-.122,.471,.545,-.122,-.829,.797,-.123,-.592,.954,-.123,.272,.354,-.123,-.927,.803,-.124,.583,.651,-.124,-.749,-.771,-.124,.624,-.316,-.125,.941,.909,-.125,.397,.475,-.125,-.871,.745,-.126,-.656,.276,-.126,-.953,.848,-.127,.514,.586,-.127,-.8,.939,-.128,.32,.401,-.128,-.907,.772,-.129,.623,.688,-.129,-.714,-.802,-.129,.584,.197,-.129,-.972,-.363,-.13,.923,.887,-.13,.442,.518,-.13,-.845,-.657,-.13,.742,.777,-.131,-.616,.962,-.131,.241,.325,-.131,-.937,.82,-.132,.557,.626,-.132,-.768,-.75,-.132,.648,.921,-.133,.367,.446,-.133,-.885,.723,-.134,-.678,-.83,-.134,.542,.246,-.134,-.96,.863,-.135,.487,.56,-.135,-.817,.807,-.136,-.575,.947,-.136,.29,.372,-.136,-.918,.79,-.137,.597,.664,-.137,-.735,-.782,-.137,.608,.9,-.138,.414,.491,-.138,-.86,.756,-.139,-.64,.294,-.139,-.945,.837,-.14,.53,.601,-.14,-.787,.931,-.141,.338,-.914,-.141,.38,.418,-.141,-.897,-.568,-.142,.811,.7,-.142,-.7,.215,-.142,-.966,-.38,-.143,.914,.877,-.143,.459,.534,-.143,-.834,.787,-.144,-.6,.955,-.144,.26,.342,-.144,-.929,.808,-.145,.571,.64,-.145,-.755,.911,-.146,.385,.463,-.146,-.874,.735,-.147,-.662,-.839,-.147,.524,.264,-.147,-.953,-.426,-.148,.893,.575,-.148,-.805,.94,-.149,.308,.389,-.149,-.909,.777,-.15,.611,.677,-.15,-.721,-.792,-.15,.592,.89,-.151,.43,.506,-.151,-.849,.767,-.152,-.624,.312,-.152,-.938,.824,-.153,.545,.615,-.153,-.774,.922,-.154,.355,.434,-.154,-.887,-.582,-.155,.798,.712,-.155,-.684,.234,-.156,-.96,.549,-.156,-.821,.797,-.157,-.583,.948,-.157,.278,.359,-.157,-.92,.795,-.158,.586,.653,-.158,-.741,.902,-.159,.401,.479,-.159,-.863,.746,-.16,-.647,-.847,-.16,.507,.282,-.161,-.946,.84,-.161,.518,.589,-.161,-.792,.932,-.162,.325,.406,-.162,-.9,-.556,-.163,.815,.763,-.163,.625,.689,-.163,-.706,.203,-.164,-.965,.88,-.164,.447,.522,-.164,-.837,.777,-.165,-.607,.955,-.165,.247,.33,-.166,-.929,-.487,-.166,.858,.812,-.166,.56,.629,-.166,-.76,.913,-.167,.372,.451,-.167,-.877,.724,-.168,-.669,.252,-.169,-.953,.855,-.169,.49,.563,-.169,-.809,.94,-.17,.295,.376,-.171,-.911,.782,-.171,.6,.666,-.171,-.726,.892,-.172,.418,.494,-.172,-.852,.757,-.173,-.631,.3,-.174,-.938,.828,-.174,.533,.603,-.174,-.778,.923,-.175,.343,.422,-.176,-.889,.701,-.176,-.691,.221,-.177,-.959,.869,-.177,.463,.537,-.177,-.825,.787,-.178,-.591,.948,-.178,.265,.347,-.179,-.921,.799,-.179,.574,.642,-.179,-.746,.903,-.18,.389,.467,-.181,-.866,.735,-.181,-.653,.27,-.182,-.946,.843,-.182,.506,.578,-.182,-.796,.932,-.183,.313,.393,-.184,-.901,.768,-.184,.614,.678,-.184,-.711,.882,-.185,.434,.51,-.186,-.84,.767,-.186,-.614,.954,-.187,.235,.317,-.187,-.93,.815,-.187,.548,.617,-.187,-.764,.914,-.188,.36,.438,-.189,-.879,.713,-.189,-.675,.239,-.19,-.952,.857,-.19,.478,.551,-.191,-.812,.94,-.192,.283,.364,-.192,-.911,.786,-.192,.588,.655,-.192,-.731,.893,-.193,.406,.482,-.194,-.854,.746,-.194,-.637,.287,-.195,-.938,.831,-.195,.521,.592,-.196,-.782,.923,-.197,.33,.41,-.197,-.891,.754,-.197,.627,.69,-.197,-.696,.871,-.198,.45,.525,-.199,-.828,.777,-.199,-.598,.947,-.2,.253,.335,-.2,-.921,.802,-.2,.562,.63,-.201,-.75,.904,-.202,.377,.454,-.202,-.868,.724,-.202,-.659,.257,-.203,-.945,.846,-.203,.494,.566,-.204,-.799,.932,-.205,.3,.381,-.205,-.902,.772,-.205,.602,.667,-.206,-.716,.883,-.207,.422,.497,-.207,-.843,.756,-.207,-.621,.305,-.208,-.929,.818,-.208,.536,.605,-.209,-.768,.914,-.21,.347,.426,-.21,-.88,.702,-.211,-.681,.227,-.211,-.951,.859,-.212,.466,.539,-.212,-.815,-.673,-.212,.709,.939,-.213,.27,.351,-.213,-.912,.789,-.213,.576,.643,-.214,-.736,.894,-.215,.393,.47,-.215,-.856,.735,-.216,-.643,.275,-.216,-.937,.833,-.217,.509,.579,-.217,-.786,-.707,-.217,.673,.923,-.218,.318,.397,-.218,-.892,.758,-.218,.615,.679,-.219,-.701,.872,-.22,.438,.512,-.22,-.83,-.649,-.22,.728,.766,-.221,-.604,.945,-.221,.24,.322,-.221,-.921,.618,-.222,-.754,.904,-.223,.364,.442,-.223,-.869,.713,-.224,-.665,.245,-.224,-.943,.847,-.225,.481,.553,-.225,-.802,-.684,-.225,.693,.631,-.225,.742,.931,-.226,.288,.368,-.226,-.902,.775,-.227,.589,.655,-.227,-.721,-.77,-.227,.596,.884,-.228,.409,.485,-.228,-.844,.745,-.229,-.627,.292,-.229,-.929,.821,-.23,.523,.593,-.23,-.772,.914,-.231,.335,.413,-.231,-.881,.743,-.232,.628,.69,-.232,-.686,.861,-.233,.453,.527,-.233,-.818,-.661,-.233,.713,.937,-.234,.258,.339,-.234,-.911,.792,-.235,.564,.631,-.235,-.74,.894,-.236,.38,.457,-.236,-.858,.723,-.237,-.649,.262,-.237,-.935,.835,-.238,.496,.567,-.238,-.789,-.696,-.238,.678,-.961,-.239,-.14,.922,-.239,.305,.384,-.239,-.892,.761,-.24,.603,.667,-.24,-.706,-.779,-.24,.579,.873,-.241,.425,.5,-.241,-.832,-.637,-.241,.732,.755,-.242,-.61,.943,-.242,.228,.309,-.242,-.92,.808,-.243,.537,.606,-.243,-.758,.904,-.244,.351,.429,-.244,-.87,-.574,-.244,.782,.701,-.245,-.67,.849,-.246,.468,.541,-.246,-.804,-.672,-.246,.698,.636,-.247,.731,.929,-.247,.275,.355,-.247,-.902,.778,-.248,.577,.643,-.248,-.725,-.759,-.248,.602,.884,-.249,.396,.472,-.249,-.846,.733,-.25,-.632,.279,-.25,-.927,.823,-.251,.51,.58,-.251,-.775,.913,-.252,.322,.4,-.252,-.881,.747,-.253,.615,.678,-.253,-.69,-.788,-.253,.561,.861,-.254,.44,.514,-.254,-.819,-.649,-.254,.717,.935,-.255,.245,.326,-.255,-.91,.794,-.256,.551,.618,-.256,-.743,.894,-.257,.367,.444,-.257,-.858,-.587,-.258,.768,.711,-.258,-.654,.249,-.258,-.933,.836,-.259,.483,.554,-.259,-.791,-.684,-.259,.682,.62,-.26,.741,.92,-.26,.292,.371,-.26,-.891,.764,-.261,.59,.655,-.261,-.71,-.768,-.261,.585,.873,-.262,.412,.487,-.262,-.833,-.624,-.263,.736,.743,-.263,-.616,.941,-.263,.215,.296,-.263,-.918,.81,-.264,.524,.593,-.264,-.761,.903,-.265,.338,.416,-.265,-.87,-.561,-.266,.784,.689,-.266,-.674,.849,-.267,.455,.528,-.267,-.806,-.66,-.268,.702,.641,-.268,.719,.927,-.268,.262,.781,-.269,.564,.63,-.269,-.728,.883,-.27,.383,.459,-.27,-.846,-.599,-.271,.753,.721,-.271,-.637,.267,-.271,-.925,.568,-.272,-.777,-.694,-.273,.666,.911,-.273,.309,.387,-.273,-.881,.75,-.274,.603,.666,-.274,-.694,-.776,-.274,.567,.861,-.275,.427,.501,-.275,-.821,-.636,-.276,.721,.662,-.276,.697,.933,-.276,.232,.313,-.276,-.909,.796,-.277,.538,.606,-.277,-.746,.893,-.278,.354,.431,-.278,-.858,-.574,-.279,.77,.699,-.279,-.658,.837,-.28,.47,.541,-.28,-.793,-.671,-.281,.686,.625,-.281,.729,.918,-.281,.279,.358,-.281,-.89,.766,-.282,.577,.642,-.282,-.713,-.756,-.283,.59,.872,-.283,.399,.474,-.283,-.834,-.612,-.284,.739,.682,-.284,.674,.731,-.284,-.621,.937,-.284,.202,.283,-.285,-.916,.811,-.285,.511,.58,-.285,-.763,-.704,-.286,.65,.901,-.286,.325,.403,-.286,-.869,-.548,-.287,.786,.676,-.287,-.678,-.784,-.288,.55,.849,-.288,.442,.515,-.288,-.807,-.648,-.289,.705,.646,-.289,.707,.924,-.289,.25,.329,-.29,-.899,.782,-.29,.551,.618,-.29,-.731,.882,-.291,.37,.446,-.291,-.846,-.586,-.292,.756,.709,-.292,-.642,.824,-.293,.484,.554,-.293,-.779,-.682,-.294,.67,.909,-.294,.296,.374,-.295,-.879,-.522,-.295,.801,.653,-.295,-.697,-.764,-.296,.573,.861,-.296,.414,.488,-.296,-.821,-.623,-.297,.723,.666,-.297,.684,.74,-.297,-.604,.929,-.297,.22,.797,-.298,.525,.593,-.298,-.748,-.714,-.299,.633,.891,-.299,.341,.418,-.3,-.858,-.561,-.3,.772,.687,-.3,-.662,.837,-.301,.457,.528,-.301,-.794,-.658,-.302,.69,.629,-.302,.716,.915,-.302,.266,.345,-.303,-.888,.768,-.303,.564,.629,-.303,-.716,-.744,-.304,.595,.871,-.304,.386,.46,-.305,-.834,-.599,-.305,.741,.718,-.305,-.625,.811,-.306,.498,.567,-.306,-.765,-.692,-.307,.654,.899,-.307,.312,.39,-.308,-.868,-.535,-.308,.787,.664,-.308,-.682,-.772,-.309,.556,.849,-.309,.429,.502,-.31,-.808,-.635,-.31,.708,.65,-.31,.694,.921,-.311,.237,.316,-.311,-.896,.783,-.311,.538,.604,-.311,-.733,-.723,-.312,.617,.88,-.312,.357,.433,-.313,-.846,-.573,-.313,.757,.696,-.313,-.646,.824,-.314,.471,.541,-.315,-.78,-.669,-.315,.674,.906,-.316,.283,.361,-.316,-.878,-.508,-.316,.801,.64,-.316,-.7,-.752,-.317,.578,.859,-.317,.401,.474,-.318,-.821,-.61,-.318,.726,.67,-.318,.671,.727,-.318,-.608,.925,-.319,.207,.798,-.319,.512,.579,-.32,-.75,-.701,-.32,.637,.889,-.321,.328,.405,-.321,-.856,-.548,-.321,.773,.674,-.321,-.665,-.779,-.322,.538,.836,-.322,.443,.515,-.323,-.794,-.645,-.323,.692,.633,-.323,.703,.912,-.324,.253,.332,-.324,-.886,.769,-.324,.551,.616,-.325,-.718,-.731,-.325,.6,.869,-.326,.372,.447,-.326,-.833,-.585,-.326,.742,.705,-.326,-.629,.811,-.327,.485,.554,-.328,-.766,-.679,-.328,.657,.896,-.329,.299,.376,-.329,-.866,-.521,-.329,.787,.65,-.33,-.684,-.76,-.33,.561,.847,-.331,.416,.488,-.331,-.808,-.621,-.331,.71,.653,-.331,.681,.916,-.332,.224,.784,-.332,.525,.591,-.333,-.735,-.71,-.333,.621,.878,-.334,.344,.419,-.334,-.844,-.56,-.334,.758,.683,-.335,-.649,-.786,-.335,.52,.823,-.336,.457,.528,-.336,-.78,-.655,-.336,.676,.902,-.337,.27,.348,-.337,-.875,-.495,-.337,.801,.627,-.338,-.702,-.739,-.338,.582,.857,-.339,.387,.461,-.339,-.82,-.597,-.339,.727,.714,-.34,-.612,.798,-.341,.498,.566,-.341,-.751,-.688,-.341,.641,.885,-.342,.315,.391,-.342,-.854,-.534,-.342,.773,.66,-.343,-.668,-.767,-.343,.543,.835,-.344,.43,.501,-.344,-.794,-.632,-.344,.695,.637,-.344,.69,.907,-.345,.241,.319,-.345,-.883,-.468,-.345,.814,.602,-.346,-.72,-.718,-.346,.604,.867,-.347,.359,.433,-.347,-.832,-.572,-.347,.743,.692,-.348,-.632,-.792,-.348,.502,.81,-.349,.471,.54,-.349,-.766,-.665,-.349,.66,.892,-.35,.286,.363,-.35,-.864,-.508,-.35,.787,.637,-.351,-.687,-.747,-.351,.565,.845,-.352,.402,.474,-.352,-.807,-.608,-.352,.712,.656,-.352,.667,-.44,-.353,.825,.784,-.354,.511,.577,-.354,-.736,-.697,-.354,.624,.875,-.355,.33,.406,-.355,-.842,-.546,-.355,.759,.67,-.356,-.652,-.773,-.356,.525,.822,-.357,.444,.514,-.357,-.78,-.642,-.357,.679,.898,-.358,.257,.334,-.358,-.872,-.481,-.358,.8,.613,-.359,-.704,-.726,-.359,.586,.855,-.36,.374,.447,-.36,-.819,-.583,-.36,.728,.701,-.361,-.616,-.797,-.361,.484,-.413,-.362,.836,.797,-.362,.484,.552,-.362,-.751,-.674,-.362,.644,.882,-.363,.302,.378,-.363,-.852,-.52,-.363,.773,.647,-.364,-.67,-.753,-.364,.547,.833,-.365,.416,.487,-.365,-.793,-.618,-.365,.696,.639,-.366,.676,.902,-.366,.228,-.454,-.367,.812,.769,-.367,.523,.588,-.367,-.721,-.705,-.367,.607,.863,-.368,.346,.42,-.368,-.83,-.558,-.368,.744,.679,-.369,-.635,-.779,-.369,.507,.809,-.37,.457,.526,-.37,-.766,-.651,-.37,.662,.888,-.371,.273,.349,-.371,-.86,-.494,-.372,.786,.623,-.372,-.688,-.733,-.372,.569,.843,-.373,.388,.461,-.373,-.805,-.594,-.373,.713,.658,-.374,.654,-.427,-.375,.823,.783,-.375,.497,.563,-.375,-.736,-.683,-.375,.627,.871,-.376,.317,.392,-.376,-.84,-.532,-.377,.758,.656,-.377,-.654,-.76,-.377,.53,.82,-.378,.43,.5,-.378,-.779,-.628,-.378,.68,.623,-.379,.685,.893,-.379,.244,.321,-.379,-.868,-.467,-.38,.799,.755,-.38,.535,.599,-.38,-.705,-.712,-.38,.59,.851,-.381,.36,.433,-.381,-.817,-.569,-.382,.729,.687,-.382,-.618,-.784,-.382,.489,-.399,-.383,.833,.795,-.383,.47,.538,-.383,-.751,-.66,-.383,.646,.877,-.384,.288,.364,-.384,-.848,-.506,-.385,.772,.633,-.385,-.672,-.74,-.385,.551,.83,-.386,.402,.473,-.386,-.792,-.604,-.387,.697,.641,-.387,.663,-.44,-.388,.81,.768,-.388,.509,.574,-.388,-.721,-.691,-.388,.61,.859,-.389,.332,.406,-.389,-.827,-.544,-.39,.743,-.765,-.39,.512,.807,-.391,.443,.512,-.391,-.765,-.637,-.392,.664,.883,-.392,.26,.336,-.392,-.856,-.48,-.393,.785,.609,-.393,-.689,-.719,-.393,.572,.839,-.394,.375,.447,-.394,-.803,-.58,-.395,.713,.66,-.395,.64,-.789,-.395,.471,-.413,-.396,.82,.781,-.396,.483,.549,-.396,-.736,-.669,-.397,.629,.866,-.397,.304,.378,-.397,-.836,-.518,-.398,.757,.642,-.398,-.655,-.746,-.398,.534,.817,-.399,.416,.486,-.399,-.778,-.614,-.4,.681,.625,-.4,.671,.887,-.4,.231,.307,-.4,-.863,-.453,-.401,.796,.754,-.401,.521,.585,-.401,-.705,-.698,-.402,.592,.847,-.402,.347,.419,-.402,-.814,-.555,-.403,.728,-.77,-.403,.494,-.385,-.404,.83,.793,-.404,.456,.524,-.404,-.75,-.646,-.405,.647,.872,-.405,.275,.35,-.405,-.844,-.492,-.406,.77,.618,-.406,-.673,-.726,-.407,.555,.827,-.407,.388,.459,-.407,-.789,-.59,-.408,.697,.643,-.408,.648,-.793,-.408,.453,-.426,-.409,.807,.767,-.409,.495,.56,-.409,-.72,-.677,-.41,.612,.855,-.41,.318,.392,-.41,-.823,-.529,-.411,.742,-.752,-.412,.516,.804,-.412,.429,.498,-.412,-.763,-.623,-.413,.665,.877,-.413,.246,.322,-.414,-.852,-.465,-.414,.782,.594,-.414,-.689,-.705,-.415,.575,.835,-.415,.361,.432,-.415,-.8,-.565,-.416,.713,-.775,-.417,.475,-.399,-.417,.817,.779,-.417,.468,.535,-.417,-.735,-.654,-.418,.63,.861,-.418,.29,.364,-.419,-.832,-.503,-.419,.756,-.732,-.42,.537,.814,-.42,.402,.471,-.42,-.775,-.599,-.421,.681,.626,-.421,.656,-.796,-.422,.434,-.439,-.422,.793,.752,-.422,.506,.57,-.422,-.705,-.684,-.423,.595,.843,-.423,.333,.405,-.424,-.81,-.54,-.424,.727,-.756,-.425,.498,-.371,-.425,.826,.79,-.425,.442,.509,-.425,-.748,-.632,-.426,.648,.866,-.426,.262,.336,-.427,-.84,-.477,-.427,.768,-.712,-.428,.557,.822,-.428,.374,.445,-.429,-.786,-.575,-.429,.697,-.779,-.43,.457,-.412,-.43,.803,.764,-.43,.48,.545,-.43,-.719,-.662,-.431,.613,.849,-.431,.305,.378,-.432,-.819,-.515,-.432,.741,-.737,-.433,.519,.8,-.433,.415,.483,-.434,-.761,-.608,-.434,.665,.87,-.435,.233,-.799,-.435,.416,.308,-.435,-.846,-.451,-.435,.779,.58,-.435,-.689,-.691,-.436,.577,.83,-.436,.347,.418,-.437,-.797,-.55,-.437,.712,-.761,-.438,.479,-.384,-.438,.813,.776,-.438,.454,.52,-.439,-.733,-.64,-.439,.631,.855,-.44,.277,.35,-.44,-.827,-.489,-.44,.753,-.717,-.441,.54,.809,-.441,.388,.457,-.442,-.772,-.584,-.442,.681,-.782,-.443,.439,-.424,-.443,.79,.555,-.444,-.704,-.669,-.444,.596,.837,-.445,.319,.391,-.445,-.806,-.525,-.445,.725,-.742,-.446,.501,-.357,-.446,.821,.786,-.446,.427,.494,-.447,-.746,-.617,-.447,.648,.859,-.448,.248,.323,-.448,-.834,-.463,-.448,.765,.589,-.449,-.672,-.697,-.449,.559,.817,-.45,.36,.43,-.45,-.783,-.56,-.45,.696,-.764,-.451,.461,-.397,-.451,.799,.761,-.451,.466,.53,-.452,-.718,-.647,-.452,.614,.843,-.453,.291,.364,-.453,-.814,-.5,-.453,.738,-.722,-.454,.522,.796,-.455,.4,.468,-.455,-.758,-.593,-.455,.664,-.785,-.456,.42,.295,-.456,-.84,-.436,-.456,.776,.565,-.457,-.688,-.676,-.457,.579,.825,-.458,.333,.404,-.458,-.792,-.535,-.458,.71,-.746,-.459,.483,-.37,-.459,.807,.772,-.46,.439,.505,-.46,-.73,-.624,-.46,.631,.848,-.461,.263,.336,-.461,-.821,-.474,-.461,.75,-.702,-.462,.542,.804,-.463,.373,.442,-.463,-.768,-.569,-.463,.679,-.767,-.464,.443,-.41,-.464,.785,.746,-.465,.477,.54,-.465,-.702,-.654,-.465,.597,.831,-.466,.305,.377,-.466,-.801,-.51,-.466,.723,-.727,-.467,.504,.782,-.468,.413,.479,-.468,-.743,-.601,-.468,.648,-.787,-.469,.402,.309,-.469,-.828,-.448,-.469,.761,.574,-.47,-.671,-.681,-.47,.561,.812,-.471,.346,.416,-.471,-.778,-.545,-.471,.694,-.749,-.472,.464,-.383,-.472,.794,.757,-.473,.451,.515,-.473,-.715,-.632,-.473,.614,.836,-.474,.277,.349,-.474,-.808,-.485,-.474,.735,-.707,-.475,.524,.79,-.476,.386,.454,-.476,-.754,-.578,-.476,.663,-.77,-.477,.424,-.422,-.477,.771,.549,-.478,-.686,-.66,-.478,.579,.818,-.479,.319,.389,-.479,-.787,-.52,-.479,.707,-.731,-.48,.485,.767,-.481,.424,.49,-.481,-.727,-.609,-.481,.631,.322,-.482,-.815,-.459,-.482,.746,-.687,-.483,.543,.798,-.484,.359,.427,-.484,-.764,-.554,-.484,.677,-.752,-.485,.446,-.395,-.486,.78,.525,-.486,-.699,-.638,-.486,.597,.823,-.487,.291,.362,-.487,-.795,-.495,-.487,.719,-.711,-.488,.506,.776,-.489,.398,.464,-.489,-.738,-.586,-.489,.646,-.771,-.49,.406,.295,-.49,-.82,-.433,-.491,.756,.558,-.491,-.669,-.666,-.491,.562,.805,-.492,.332,.401,-.492,-.773,-.529,-.492,.691,-.734,-.493,.467,-.368,-.494,.788,.753,-.494,.436,.5,-.494,-.711,-.616,-.494,.613,.828,-.495,.264,.335,-.495,-.802,-.469,-.496,.731,-.691,-.496,.525,.784,-.497,.371,.438,-.497,-.749,-.562,-.497,.661,-.754,-.498,.428,-.407,-.499,.765,.534,-.499,-.683,-.644,-.499,.579,.811,-.5,.305,.374,-.5,-.781,-.505,-.501,.704,-.715,-.501,.488,.762,-.502,.41,.475,-.502,-.723,-.593,-.502,.629,.308,-.503,-.807,-.444,-.504,.741,-.671,-.504,.544,.791,-.505,.345,.412,-.505,-.758,-.538,-.506,.675,-.736,-.506,.449,-.38,-.507,.774,.509,-.507,-.695,-.622,-.507,.596,.815,-.508,.277,.348,-.508,-.788,-.479,-.509,.715,-.695,-.509,.507,.77,-.51,.383,.449,-.51,-.734,-.57,-.511,.644,-.756,-.511,.409,.281,-.511,-.812,-.418,-.512,.751,-.65,-.512,.562,.797,-.513,.318,.386,-.513,-.767,-.514,-.514,.687,-.718,-.514,.469,.747,-.515,.421,.484,-.515,-.707,-.6,-.516,.612,.321,-.516,-.794,-.454,-.517,.726,-.675,-.517,.526,.777,-.518,.357,.423,-.518,-.743,-.546,-.519,.658,-.738,-.519,.43,-.392,-.52,.759,.518,-.52,-.679,-.628,-.521,.578,.802,-.521,.291,.36,-.521,-.774,-.489,-.522,.699,-.699,-.522,.489,.756,-.523,.394,.459,-.523,-.718,-.577,-.524,.627,-.757,-.524,.391,.294,-.524,-.799,-.428,-.525,.736,-.654,-.526,.544,.784,-.526,.33,.397,-.526,-.752,-.522,-.527,.671,-.72,-.527,.451,.493,-.528,-.691,-.606,-.529,.595,.333,-.529,-.78,-.464,-.53,.71,-.679,-.531,.508,.763,-.531,.368,.433,-.531,-.728,-.739,-.532,.412,-.403,-.533,.744,-.633,-.534,.561,.789,-.534,.303,.371,-.534,-.759,-.701,-.536,.471,.468,-.536,-.702,.306,-.538,-.786,-.438,-.538,.72,-.658,-.539,.526,.77,-.539,.342,.408,-.539,-.737,-.722,-.541,.433,-.377,-.541,.752,.502,-.541,-.675,-.611,-.542,.577,.793,-.542,.277,.345,-.543,-.766,-.682,-.544,.489,.748,-.544,.379,.443,-.544,-.712,.28,-.546,-.79,-.413,-.546,.729,-.638,-.547,.543,.775,-.547,.315,.382,-.548,-.745,-.703,-.549,.452,.477,-.549,-.686,-.589,-.55,.592,.318,-.551,-.772,-.448,-.551,.704,-.662,-.552,.508,.755,-.552,.353,.418,-.553,-.721,-.723,-.554,.414,-.387,-.554,.737,.78,-.555,.289,.356,-.556,-.751,-.684,-.557,.471,.452,-.558,-.696,.292,-.559,-.776,-.641,-.56,.525,.392,-.561,-.729,-.704,-.562,.434,-.361,-.562,.744,.485,-.563,-.669,-.594,-.563,.574,.33,-.564,-.757,-.665,-.565,.489,.427,-.566,-.705,.266,-.567,-.78,-.62,-.568,.541,.367,-.569,-.736,-.686,-.57,.453,.461,-.571,-.68,.304,-.572,-.762,-.644,-.573,.507,.402,-.574,-.714,-.705,-.575,.415,.341,-.577,-.742,-.666,-.578,.471,.436,-.579,-.689,.278,-.58,-.766,-.624,-.581,.523,.377,-.582,-.721,-.687,-.583,.434,.315,-.585,-.747,-.647,-.586,.488,.411,-.587,-.698,.251,-.588,-.769,.351,-.59,-.727,-.668,-.591,.453,.289,-.593,-.752,-.626,-.594,.505,.386,-.595,-.705,-.687,-.596,.416,.326,-.598,-.732,-.648,-.599,.47,.42,-.6,-.681,.263,-.601,-.755,.361,-.603,-.711,-.668,-.604,.434,.3,-.606,-.737,-.628,-.607,.486,.395,-.608,-.689,.237,-.609,-.757,.336,-.611,-.717,-.649,-.612,.452,.274,-.614,-.74,-.608,-.615,.502,.37,-.616,-.695,.31,-.619,-.721,-.783,-.62,.057,-.629,-.62,.468,.403,-.621,-.672,.249,-.622,-.742,.345,-.624,-.701,.285,-.627,-.725,.224,-.63,-.743,.32,-.632,-.706,.26,-.635,-.727,.354,-.637,-.685,.295,-.64,-.709,-.765,-.641,.065,.235,-.643,-.729,.329,-.645,-.689,.27,-.648,-.712,.304,-.653,-.693,.245,-.657,-.713,-.628,-.66,.412,.28,-.662,-.696,.313,-.667,-.677,.255,-.67,-.698,-.736,-.67,.095,-.626,-.673,.394,.289,-.675,-.679,.231,-.678,-.698,-.608,-.681,.409,.264,-.683,-.681,.297,-.688,-.663,.24,-.691,-.682,-.715,-.691,.101,.273,-.696,-.664,.216,-.699,-.682,-.704,-.7,.122,.249,-.704,-.665,.192,-.707,-.681,-.692,-.708,.143,.225,-.712,-.665,-.679,-.716,.163,.257,-.717,-.648,.202,-.72,-.664,-.682,-.721,.127,.234,-.725,-.648,.178,-.728,-.662,.264,-.73,-.63,.21,-.733,-.647,.241,-.738,-.63,.187,-.741,-.645,.218,-.746,-.629,.248,-.751,-.612,.195,-.754,-.627,.225,-.759,-.61,.173,-.762,-.623,.203,-.767,-.608,.181,-.776,-.605,.209,-.781,-.589,.31,-.787,-.533,.187,-.789,-.586,.215,-.794,-.569,.193,-.802,-.566,.219,-.807,-.549,.198,-.815,-.545,.223,-.82,-.527,.217,-.898,-.382,.197,-.906,-.374,-.094,-.909,.406,-.059,-.912,.405,.242,-.914,.326,.177,-.915,-.364,-.161,-.916,.367,-.276,-.917,.289,-.078,-.917,.391,-.206,-.918,.339,.008,-.918,.395,.218,-.919,.328,.19,-.92,-.344,-.044,-.92,.389,-.174,-.921,.348,.04,-.922,.386,-.282,-.922,.266,.24,-.922,.304,-.095,-.922,.375,.158,-.923,-.352,-.216,-.923,.318,-.012,-.923,.384,.195,-.924,.329,-.142,-.924,.355,-.254,-.925,.283,.259,-.925,.277,-.062,-.925,.374,.148,-.926,.348,-.186,-.926,.328,.02,-.927,.376,-.286,-.927,.244,.217,-.927,.306,-.11,-.927,.358,.17,-.928,-.332,-.225,-.928,.297,-.03,-.928,.37,.173,-.929,.328,-.155,-.929,.336,.049,-.93,.365,-.259,-.93,.261,.237,-.93,.281,-.078,-.93,.358,.126,-.931,.343,-.196,-.931,.308,0,-.932,.364,-.288,-.932,.221,.195,-.932,.306,-.124,-.932,.34,-.232,-.933,.275,.254,-.933,.255,-.048,-.933,.356,-.31,-.934,.178,.15,-.934,.324,-.166,-.934,.316,.03,-.935,.354,-.263,-.935,.239,.214,-.935,.282,-.093,-.935,.341,-.327,-.936,.133,.151,-.936,-.319,.104,-.936,.337,-.203,-.936,.287,.268,-.936,.227,-.018,-.937,.35,-.288,-.937,.199,.172,-.937,.304,-.136,-.937,.321,.057,-.938,.343,-.236,-.938,.253,.232,-.938,.257,-.063,-.938,.34,.332,-.939,.093,-.307,-.939,.156,.121,-.939,-.322,.128,-.939,.319,-.175,-.939,.296,.279,-.939,.2,.011,-.94,.342,.341,-.94,.019,-.264,-.94,.216,.192,-.94,.282,-.106,-.94,.323,.16,-.941,-.299,.083,-.941,.328,-.209,-.941,.265,.246,-.941,.232,-.034,-.942,.335,.33,-.942,.063,-.286,-.942,.176,.092,-.942,-.323,.151,-.942,.3,-.146,-.942,.301,.287,-.942,.172,.038,-.943,.331,.333,-.943,-.009,-.239,-.943,.231,.209,-.943,.258,-.077,-.943,.322,.314,-.944,.105,-.302,-.944,.135,.132,-.944,-.303,.107,-.944,.312,-.182,-.944,.275,.257,-.944,.205,-.006,-.945,.328,.326,-.945,.035,-.263,-.945,.194,.17,-.945,.279,-.118,-.945,.304,.292,-.946,.143,-.312,-.946,.092,.064,-.946,.318,.322,-.946,-.036,-.213,-.946,.244,.224,-.946,.233,-.049,-.947,.319,.313,-.947,.077,-.282,-.947,.155,.103,-.947,-.304,.129,-.947,.294,-.154,-.947,.281,.266,-.947,.178,.02,-.948,.318,.318,-.948,.008,-.24,-.948,.209,.187,-.948,.257,-.089,-.948,.304,.295,-.949,.116,-.295,-.949,.114,.141,-.949,-.283,.087,-.949,.303,.309,-.949,-.06,-.187,-.949,.253,.235,-.949,.208,-.022,-.95,.313,.309,-.95,.049,-.261,-.95,.172,.149,-.95,.274,-.127,-.95,.284,.271,-.951,.151,-.302,-.951,.072,.045,-.951,.306,.309,-.951,-.018,-.215,-.951,.222,.202,-.951,.233,-.062,-.952,.301,.294,-.952,.088,-.276,-.952,.134,.113,-.952,-.285,.109,-.952,.286,-.161,-.952,.26,-.057,-.952,-.3,.244,-.952,.182,.004,-.953,.304,.302,-.953,.023,-.238,-.953,.187,.166,-.953,.253,-.1,-.953,.285,.274,-.954,.124,-.286,-.954,.094,.147,-.954,-.262,.068,-.954,.292,.297,-.954,-.042,-.19,-.954,.231,-.016,-.954,-.299,.213,-.954,.209,-.036,-.955,.296,.291,-.955,.061,-.256,-.955,.151,.128,-.955,.267,-.134,-.955,.263,.25,-.956,.156,-.29,-.956,.054,.028,-.956,.293,.293,-.956,-.002,-.215,-.956,.2,.18,-.956,.231,-.073,-.957,.282,.274,-.957,.098,-.268,-.957,.113,.121,-.957,-.264,.089,-.957,.276,.282,-.957,-.064,-.164,-.957,.238,-.039,-.957,-.286,.222,-.957,.184,-.011,-.958,.287,.285,-.958,.036,-.234,-.958,.166,.061,-.958,-.28,.144,-.958,.247,-.108,-.958,.264,.253,-.959,.13,-.274,-.959,.075,.05,-.959,.279,.282,-.959,-.026,-.19,-.959,.209,-.001,-.959,-.282,.191,-.959,.207,-.048,-.96,.277,-.152,-.96,-.237,.271,-.96,.072,-.248,-.96,.13,.095,-.96,-.263,.108,-.96,.258,.266,-.96,-.084,-.139,-.96,.242,.228,-.961,.159,.012,-.961,.277,.276,-.961,.012,-.212,-.961,.178,.036,-.961,-.274,.158,-.961,.226,-.083,-.962,.262,-.116,-.962,-.249,.253,-.962,.105,-.257,-.962,.093,.126,-.962,-.242,.07,-.962,.264,.268,-.962,-.047,-.166,-.962,.216,-.023,-.962,-.271,.2,-.962,.184,-.024,-.963,.269,-.164,-.963,-.215,.266,-.963,.047,-.228,-.963,.144,.07,-.963,-.26,.123,-.963,.239,.248,-.963,-.102,-.114,-.963,.242,.231,-.964,.134,.034,-.964,.264,.265,-.964,-.01,-.188,-.964,.187,.013,-.964,-.265,.169,-.964,.203,-.058,-.965,.257,-.13,-.965,-.229,.25,-.965,.08,-.239,-.965,.11,.102,-.965,-.242,.088,-.965,.247,.253,-.965,-.066,-.142,-.965,.219,-.044,-.965,-.257,.205,-.966,.16,-.002,-.966,.259,-.174,-.966,-.192,.257,-.966,.024,-.206,-.966,.156,.047,-.966,-.254,.137,-.966,.218,-.09,-.967,.24,-.096,-.967,-.237,.231,-.967,.11,-.244,-.967,.075,.053,-.967,.249,.252,-.967,-.031,-.165,-.967,.193,-.009,-.967,-.253,.177,-.967,.181,-.035,-.968,.25,-.142,-.968,-.208,.245,-.968,.057,-.219,-.968,.123,.078,-.968,-.238,.103,-.968,.228,.235,-.968,-.083,-.117,-.968,.22,-.062,-.969,-.241,.208,-.969,.136,.019,-.969,.247,-.18,-.969,-.169,.247,-.969,.003,-.184,-.969,.164,.024,-.969,-.245,.147,-.969,.197,-.066,-.97,.235,-.11,-.97,-.218,.228,-.97,.086,-.226,-.97,.09,.106,-.97,-.219,.07,-.97,.232,.237,-.97,-.049,-.141,-.97,.196,-.028,-.97,-.24,.182,-.971,.157,-.014,-.971,.239,-.151,-.971,-.186,.237,-.971,.035,-.198,-.971,.134,.055,-.971,-.232,.116,-.971,.208,.216,-.971,-.097,-.094,-.972,.217,-.077,-.972,-.223,.208,-.972,.112,.13,-.972,-.196,.037,-.972,.232,-.184,-.972,-.146,.234,-.972,-.017,-.161,-.972,.17,.004,-.972,-.233,.155,-.972,.174,-.044,-.973,.228,-.121,-.973,-.197,.222,-.973,.064,-.207,-.973,.103,.083,-.973,-.215,.084,-.973,.214,.22,-.973,-.065,-.118,-.973,.196,-.045,-.974,-.224,.184,-.974,.134,.006,-.974,.227,-.157,-.974,-.163,.226,-.974,.014,-.176,-.974,.142,.034,-.974,-.223,.125,-.974,.187,.196,-.975,-.108,-.072,-.975,.212,-.09,-.975,-.204,.204,-.975,.089,-.211,-.975,.072,.107,-.975,-.195,.053,-.975,.215,-.184,-.975,-.123,.218,-.975,-.034,-.138,-.975,.172,-.015,-.975,-.22,.159,-.976,.152,-.024,-.976,.217,-.129,-.976,-.176,.214,-.976,.042,-.186,-.976,.113,.061,-.976,-.208,.096,-.976,.194,.201,-.976,-.078,-.095,-.977,.193,-.06,-.977,-.206,.183,-.977,.111,-.21,-.977,.042,.127,-.977,-.172,.023,-.977,.212,-.16,-.977,-.141,.212,-.977,-.004,-.153,-.977,.146,.014,-.977,-.211,.132,-.977,.165,.175,-.978,-.116,-.05,-.978,.204,-.1,-.978,-.184,.198,-.978,.068,-.191,-.978,.083,.084,-.978,-.19,.066,-.978,.197,-.181,-.978,-.1,.201,-.978,-.048,-.115,-.978,.171,-.031,-.979,-.204,.16,-.979,.129,-.205,-.979,.013,.142,-.979,-.147,-.005,-.979,.204,-.134,-.979,-.154,.202,-.979,.023,-.164,-.979,.119,.04,-.979,-.198,.104,-.979,.173,-.193,-.979,-.057,.181,-.98,-.088,-.074,-.98,.187,-.072,-.98,-.187,.179,-.98,.089,-.192,-.98,.055,.104,-.98,-.17,.038,-.98,.195,-.159,-.98,-.118,.197,-.98,-.02,-.131,-.98,.147,-.003,-.98,-.197,.135,-.981,.143,-.195,-.981,-.014,.153,-.981,-.121,-.031,-.981,.192,-.107,-.981,-.162,.188,-.981,.048,-.17,-.981,.092,.063,-.981,-.182,.076,-.981,.177,-.175,-.981,-.079,.182,-.981,-.06,-.093,-.982,.167,-.044,-.982,-.186,.157,-.982,.107,-.188,-.982,.027,.12,-.982,-.147,.011,-.982,.189,-.135,-.982,-.132,.188,-.982,.006,-.142,-.982,.122,.022,-.982,-.186,.109,-.982,.151,-.182,-.983,-.038,.16,-.983,-.095,-.054,-.983,.177,-.08,-.983,-.166,.171,-.983,.068,-.172,-.983,.065,.083,-.983,-.163,.049,-.983,.176,-.155,-.983,-.096,.179,-.983,-.033,-.109,-.983,.145,-.018,-.984,-.18,.134,-.984,.12,-.18,-.984,.002,.131,-.984,-.122,-.014,-.984,.178,-.11,-.984,-.14,.175,-.984,.029,-.148,-.984,.097,.044,-.984,-.171,.083,-.984,.155,-.166,-.984,-.059,.161,-.985,-.068,-.072,-.985,.159,-.054,-.985,-.166,.151,-.985,.085,-.169,-.985,.039,.098,-.985,-.142,.024,-.985,.17,-.132,-.985,-.109,.171,-.985,-.009,-.12,-.985,.121,.006,-.985,-.17,.11,-.986,.129,-.168,-.986,-.021,.137,-.986,-.098,-.035,-.986,.164,-.085,-.986,-.144,.159,-.986,.049,-.15,-.986,.071,.062,-.986,-.153,.057,-.986,.155,-.146,-.986,-.075,.158,-.986,-.043,-.087,-.987,.138,-.029,-.987,-.16,.129,-.987,.098,-.161,-.987,.015,.108,-.987,-.12,.001,-.987,.161,-.109,-.987,-.118,.159,-.987,.013,-.126,-.987,.097,.027,-.987,-.156,.085,-.987,.133,-.152,-.988,-.04,.139,-.988,-.073,-.053,-.988,.147,-.06,-.988,-.144,.141,-.988,.065,-.147,-.988,.047,.076,-.988,-.134,.034,-.988,.15,-.125,-.988,-.087,.151,-.988,-.02,-.097,-.988,.116,-.007,-.989,-.151,.107,-.989,.106,-.15,-.989,-.006,.114,-.989,-.096,-.019,-.989,.147,-.085,-.989,-.121,.144,-.989,.032,-.127,-.989,.074,.044,-.989,-.139,.062,-.989,.132,-.134,-.989,-.055,.135,-.99,-.05,-.066,-.99,.127,-.037,-.99,-.138,.12,-.99,.076,-.14,-.99,.025,.086,-.99,-.112,.012,-.99,.14,-.103,-.99,-.094,.139,-.99,-0,-.102,-.99,.094,.012,-.99,-.137,.084,-.991,.109,-.134,-.991,-.024,.115,-.991,-.073,-.035,-.991,.131,-.062,-.991,-.119,.126,-.991,.046,-.123,-.991,.051,.056,-.991,-.12,.04,-.991,.126,-.114,-.991,-.066,.127,-.991,-.028,-.075,-.992,.106,-.017,-.992,-.128,.098,-.992,.083,-.128,-.992,.005,.09,-.992,-.09,-.006,-.992,.126,-.08,-.992,-.096,.124,-.992,.017,-.102,-.992,.071,.027,-.992,-.12,.061,-.992,.106,-.116,-.993,-.037,.11,-.993,-.051,-.046,-.993,.111,-.041,-.993,-.113,.105,-.993,.055,-.114,-.993,.03,.063,-.993,-.099,.02,-.993,.115,-.092,-.993,-.071,.115,-.993,-.01,-.078,-.993,.084,0,-.994,-.113,.076,-.994,.083,-.111,-.994,-.01,.088,-.994,-.067,-.02,-.994,.108,-.058,-.994,-.093,.105,-.994,.029,-.096,-.994,.049,.037,-.994,-.1,.04,-.994,.098,-.095,-.994,-.045,.1,-.995,-.031,-.052,-.995,.089,-.022,-.995,-.1,.083,-.995,.059,-.1,-.995,.013,.065,-.995,-.076,.004,-.995,.099,-.069,-.995,-.07,.097,-.995,.005,-.074,-.995,.061,.013,-.995,-.094,.054,-.996,.078,-.091,-.996,-.021,.08,-.996,-.046,-.028,-.996,.087,-.038,-.996,-.082,.082,-.996,.035,-.083,-.996,.03,.041,-.996,-.077,.022,-.996,.084,-.071,-.996,-.046,.083,-.996,-.014,-.051,-.997,.065,-.006,-.997,-.082,.059,-.997,.055,-.08,-.997,-.001,.058,-.997,-.053,-.007,-.997,.077,-.046,-.997,-.061,.074,-.997,.014,-.063,-.997,.039,.019,-.997,-.07,.032,-.997,.064,-.066,-.998,-.025,.064,-.998,-.026,-.029,-.998,.061,-.019,-.998,-.063,.056,-.998,.033,-.062,-.998,.013,.036,-.998,-.05,.007,-.998,.06,-.045,-.998,-.038,.057,-.998,-.002,-.04,-.998,.039,.003,-.999,-.054,.033,-.999,.04,-.05,-.999,-.007,.04,-.999,-.027,-.011,-.999,.045,-.022,-.999,-.039,.04,-.999,.013,-.037,-.999,.017,.015,-.999,-.035,.012,-.999,.034,-.029,-.999,-.016,.029,-1,-.007,-.015,-1,.023,-.004,-1,-.023,.015,-1,.012,-.013,-1,.001,0,-1,-0]);var wp=window.matchMedia("(prefers-reduced-motion: reduce)"),io={reduced:wp.matches,pointerX:0,pointerY:0,targetX:0,targetY:0};Cp();Rp();Pp();Ip();Lp();Dp();window.lucide?.createIcons();function Cp(){let i=document.querySelector("[data-tc-header]"),e=document.querySelector("[data-tc-menu-toggle]"),t=document.querySelector("[data-tc-nav-links]");if(!i)return;let n=()=>i.classList.toggle("is-scrolled",window.scrollY>20);if(n(),window.addEventListener("scroll",n,{passive:!0}),!e||!t)return;let s=r=>{e.setAttribute("aria-expanded",String(r)),e.setAttribute("aria-label",r?"Close navigation":"Open navigation"),t.classList.toggle("is-open",r),document.body.classList.toggle("menu-open",r);let a=e.querySelector("svg");a&&a.setAttribute("data-lucide",r?"x":"menu"),window.lucide?.createIcons({nodes:[e]})};e.addEventListener("click",()=>s(e.getAttribute("aria-expanded")!=="true")),t.addEventListener("click",r=>{r.target.closest("a")&&s(!1)}),document.addEventListener("keydown",r=>{r.key==="Escape"&&e.getAttribute("aria-expanded")==="true"&&(s(!1),e.focus())})}function Rp(){let i=document.querySelector("[data-tc-progress]");if(!i)return;let e=!1,t=()=>{let s=Math.max(1,document.documentElement.scrollHeight-window.innerHeight);i.style.transform=`scaleX(${Math.min(1,Math.max(0,window.scrollY/s))})`,e=!1},n=()=>{e||(e=!0,requestAnimationFrame(t))};t(),window.addEventListener("scroll",n,{passive:!0}),window.addEventListener("resize",n,{passive:!0})}function Pp(){let i=Array.from(document.querySelectorAll("[data-tc-reveal]"));if(document.body.classList.add("tc-motion"),!i.length)return;if(i.forEach(t=>{let n=Number(t.dataset.tcRevealDelay||0);n&&t.style.setProperty("--tc-delay",`${n}ms`)}),io.reduced||!("IntersectionObserver"in window)){i.forEach(t=>t.classList.add("is-in"));return}let e=new IntersectionObserver(t=>{t.forEach(n=>{n.isIntersecting&&(n.target.classList.add("is-in"),e.unobserve(n.target))})},{threshold:.12,rootMargin:"0px 0px -8%"});i.forEach(t=>e.observe(t))}function Ip(){let i=Array.from(document.querySelectorAll("[data-tc-wf-tab]")),e=document.querySelector("#tc-wf-panel");if(!i.length||!e)return;let t={outage:{code:"OUTAGE.SUPPORT",customer:"\u201CMy internet has been down since this morning. Is this a known issue?\u201D",agent:"\u201CLet me check the network signal for your area before anything else.\u201D",trace:[["Check network signal","Area-level incident lookup"],["Call diagnostics adapter","Scope: outage status only"],["Publish audit event","OutageStatusShared outcome recorded"]],result:"Sample outage trace completed"},troubleshoot:{code:"TECHNICAL.SUPPORT",customer:"\u201CMy connection keeps dropping every few minutes.\u201D",agent:"\u201CI can run an approved diagnostic and guide you through a safe first step.\u201D",trace:[["Verify account + line","Service identity confirmed"],["Call diagnostics adapter","Scope: line health checks only"],["Publish audit event","DiagnosticRunCompleted outcome recorded"]],result:"Sample troubleshooting trace completed"},change:{code:"PLAN.CHANGE",customer:"\u201CCan I move to a bigger data plan starting next cycle?\u201D",agent:"\u201CI can check eligibility and apply an approved plan change.\u201D",trace:[["Check eligibility","Plan catalogue + account state"],["Call account adapter","Scope: plan change only"],["Publish audit event","PlanChanged outcome recorded"]],result:"Sample plan-change trace completed"}},n={code:e.querySelector("[data-wf-code]"),customer:e.querySelector("[data-wf-customer]"),agent:e.querySelector("[data-wf-agent]"),stateLabel:e.querySelector("[data-wf-state]"),result:e.querySelector("[data-wf-result]"),resultBox:e.querySelector("[data-wf-result-box]"),run:e.querySelector("[data-tc-run-wf]"),steps:Array.from(e.querySelectorAll("[data-tc-trace-step]")),titles:Array.from(e.querySelectorAll("[data-trace-title]")),copies:Array.from(e.querySelectorAll("[data-trace-copy]"))},s="outage",r=[],a=()=>{r.forEach(clearTimeout),r=[],n.steps.forEach(l=>l.classList.remove("is-running","is-complete")),n.resultBox?.classList.remove("is-complete"),n.run&&(n.run.disabled=!1),n.stateLabel.textContent="Ready",n.result.textContent="No operation has run"},o=(l,u=!1)=>{s=l,a();let f=t[l];n.code.textContent=f.code,n.customer.textContent=f.customer,n.agent.textContent=f.agent,f.trace.forEach(([h,g],_)=>{n.titles[_]&&(n.titles[_].textContent=h),n.copies[_]&&(n.copies[_].textContent=g)}),i.forEach(h=>{let g=h.dataset.tcWfTab===l;h.setAttribute("aria-selected",String(g)),h.tabIndex=g?0:-1,g&&e.setAttribute("aria-labelledby",h.id)}),u&&e.focus({preventScroll:!0})},c=()=>{a(),n.run&&(n.run.disabled=!0),n.stateLabel.textContent="Running sample",n.result.textContent="Simulating governed access flow";let l=io.reduced?20:540;n.steps.forEach((u,f)=>{r.push(setTimeout(()=>{f>0&&(n.steps[f-1].classList.remove("is-running"),n.steps[f-1].classList.add("is-complete")),u.classList.add("is-running"),n.stateLabel.textContent=`Step ${f+1} of ${n.steps.length}`},f*l))}),r.push(setTimeout(()=>{let u=n.steps.at(-1);u?.classList.remove("is-running"),u?.classList.add("is-complete"),n.stateLabel.textContent="Trace complete",n.result.textContent=`${t[s].result}. No network or billing operation executed.`,n.resultBox?.classList.add("is-complete"),n.run&&(n.run.disabled=!1)},n.steps.length*l))};i.forEach((l,u)=>{l.addEventListener("click",()=>o(l.dataset.tcWfTab,!0)),l.addEventListener("keydown",f=>{let h=u;if(f.key==="ArrowRight"||f.key==="ArrowDown")h=(u+1)%i.length;else if(f.key==="ArrowLeft"||f.key==="ArrowUp")h=(u-1+i.length)%i.length;else if(f.key==="Home")h=0;else if(f.key==="End")h=i.length-1;else return;f.preventDefault(),i[h].focus(),o(i[h].dataset.tcWfTab)})}),n.run?.addEventListener("click",c),o(s)}function Lp(){let i=Array.from(document.querySelectorAll("[data-tc-call]"));if(!i.length)return;let e=[{heading:"TC-4F21 / OUTAGE",status:"SIGNAL CHECKED",scope:"NETWORK STATUS",resolution:"Update shared",transcript:"Is there an outage in my area right now?"},{heading:"TC-2A88 / DIAGNOSTIC",status:"LINE VERIFIED",scope:"LINE HEALTH",resolution:"Diagnostic run",transcript:"My connection keeps dropping."},{heading:"TC-9D06 / PLAN CHANGE",status:"ELIGIBILITY CHECKED",scope:"ACCOUNT SERVICE",resolution:"Plan updated",transcript:"Can I upgrade my data plan?"}],t={heading:document.querySelector("[data-tc-call-heading]"),status:document.querySelector("[data-tc-call-status]"),scope:document.querySelector("[data-tc-call-scope]"),resolution:document.querySelector("[data-tc-call-resolution]"),transcript:document.querySelector("[data-tc-call-transcript]")};i.forEach((n,s)=>{n.addEventListener("click",()=>{let r=e[s];i.forEach(a=>{a.classList.remove("is-selected"),a.setAttribute("aria-pressed","false")}),n.classList.add("is-selected"),n.setAttribute("aria-pressed","true"),Object.entries(t).forEach(([a,o])=>{o&&(o.textContent=r[a])})})})}function Dp(){let i=document.querySelector("[data-tc-canvas-stage]"),e=document.querySelector("#tcGlobe"),t=document.querySelector("[data-tc-hero]");if(!i||!e||!t||io.reduced)return;let n;try{n=new b0({canvas:e,alpha:!0,antialias:!0,powerPreference:"high-performance"})}catch{return}n.setClearColor(329223,0),n.outputColorSpace=Dt;let s=new Ki,r=new Rt(42,1,.1,100),a=new hn,o=new hn;a.rotation.z=.41,a.rotation.x=-.16,a.add(o),s.add(a);let c=new C0(n);c.addPass(new R0(s,r));let l=new Bi(new Re(1,1),.7,.55,.1);c.addPass(l);let u=2.6,f=(()=>{let O=document.createElement("canvas");O.width=O.height=64;let Q=O.getContext("2d"),te=Q.createRadialGradient(32,32,0,32,32,32);return te.addColorStop(0,"rgba(255,255,255,1)"),te.addColorStop(.35,"rgba(255,255,255,.9)"),te.addColorStop(.7,"rgba(255,255,255,.2)"),te.addColorStop(1,"rgba(255,255,255,0)"),Q.fillStyle=te,Q.fillRect(0,0,64,64),new ss(O)})(),h=new Et(new ls(u*.985,48,48),new pn({color:461325}));o.add(h);let g=ci.length/3,_=new Float32Array(ci.length),M=new Float32Array(ci.length),m=new Le(7648972);for(let O=0;O<g;O+=1){let Q=ci[O*3],te=ci[O*3+1],de=ci[O*3+2];_[O*3]=Q*u,_[O*3+1]=te*u,_[O*3+2]=de*u;let me=.7+O*12.9898%1*.3;M[O*3]=m.r*me,M[O*3+1]=m.g*me,M[O*3+2]=m.b*me}let d=new Tt;d.setAttribute("position",new Pt(_,3)),d.setAttribute("color",new Pt(M,3));let A=new Ci({size:.044,map:f,vertexColors:!0,transparent:!0,opacity:.95,depthWrite:!1,depthTest:!0,blending:Tn,sizeAttenuation:!0});o.add(new ns(d,A));let C=new Et(new os(u*1.06,u*1.064,128),new pn({color:4577535,transparent:!0,opacity:.1,side:qt}));C.rotation.x=Math.PI/2,o.add(C);let y=3.2,E=1,b=0,w=!0,x=0,T=0,I=!1,R=0,F=0,Y=.0016,Z=()=>{let O=Math.max(1,window.innerWidth),Q=Math.max(1,window.innerHeight),te=Math.min(window.devicePixelRatio||1,O<720?1.3:1.7);n.setPixelRatio(te),n.setSize(O,Q,!1),c.setPixelRatio(te),c.setSize(O,Q),l.resolution.set(O,Q),r.aspect=O/Q,r.fov=O<720?46:42,r.position.set(0,0,O<720?8.4:7.4),y=O<720?0:O<1080?1.35:1.85,E=O<720?.66:O<1080?.74:.8,a.position.set(y,O<720?1.4:.1,0),a.scale.setScalar(E),r.updateProjectionMatrix()},z=()=>{let O=t.getBoundingClientRect();w=O.bottom>0&&O.top<window.innerHeight,w&&!b&&(b=requestAnimationFrame(H))};e.addEventListener("pointerdown",O=>{I=!0,R=O.clientX,F=O.clientY,e.classList.add("is-dragging"),e.setPointerCapture?.(O.pointerId)}),window.addEventListener("pointermove",O=>{if(!I)return;let Q=O.clientX-R,te=O.clientY-F;R=O.clientX,F=O.clientY,x=Q*.006,T=te*.006,o.rotation.y+=x,a.rotation.x=Math.max(-.7,Math.min(.5,a.rotation.x+T)),b||(b=requestAnimationFrame(H))});let X=O=>{I&&(I=!1,e.classList.remove("is-dragging"),O&&O.pointerId!=null&&e.releasePointerCapture?.(O.pointerId))};window.addEventListener("pointerup",X),window.addEventListener("pointercancel",X);function H(O){b=0;let Q=O*.001;I||(x+=(Y-x)*.03,T*=.9,o.rotation.y+=x,Math.abs(T)>1e-5&&(a.rotation.x=Math.max(-.7,Math.min(.5,a.rotation.x+T)))),c.render(),i.classList.contains("is-ready")||i.classList.add("is-ready"),w&&!document.hidden&&(b=requestAnimationFrame(H))}Z(),z(),H(0),window.addEventListener("resize",()=>{Z(),z()},{passive:!0}),window.addEventListener("scroll",z,{passive:!0}),document.addEventListener("visibilitychange",()=>{!document.hidden&&w&&!b&&(b=requestAnimationFrame(H))})}})();
