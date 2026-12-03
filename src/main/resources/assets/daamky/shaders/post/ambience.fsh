#version 330 core
#extension GL_ARB_separate_shader_objects : require

#include <daamky:stable_noise.glsl>
#include <daamky:ambience_sakura.glsl>
layout(location = 0) in vec2 uv;
layout(location = 0) out vec4 finalColor;
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D HeightSampler;
uniform sampler2D ImportedSkySampler;
layout(std140) uniform AmbienceUniforms {
    mat4 InverseVP;
    mat4 VP;
    vec4 Screen;
    vec4 Sky;
    vec4 Fog;
    vec4 Effects;
    vec4 FogEnd;
    vec4 WinterParams;
    vec4 CameraPos; // world position; w = snow elapsed seconds + 1 (zero when disabled)
    vec4 Storm; // presence, rain, wetness, lightning flash
    vec4 Lightning; // fixed world x/y/z, shape seed
    vec4 LightningFrame; // strike plane normal x/z, age, rain density multiplier
    vec4 HeightMap; // world origin x/z, size, pixel angular width
    vec4 RainWind; // x/z displacement per block fallen, two reserved components
};
vec3 positionAt(vec2 coord,float depth) {
    vec4 p=InverseVP*vec4(coord*2-1,Screen.w>.5 ? depth:depth*2-1,1);
    return p.xyz/p.w;
}
float hash(vec3 p) {
    return daamkyHash(p);
}
float noise(vec2 p) {
    vec2 i=floor(p),f=fract(p);f=f*f*(3-2*f);
    return mix(mix(hash(vec3(i,0)),hash(vec3(i+vec2(1,0),0)),f.x),
               mix(hash(vec3(i+vec2(0,1),0)),hash(vec3(i+1,0)),f.x),f.y);
}
float cloudNoise(vec2 p) {
    float sum=0,weight=.53;
    for(int i=0;i<5;i++) {
        sum+=noise(p)*weight;
        p=mat2(1.6,1.2,-1.2,1.6)*p+vec2(3.1,7.4);
        weight*=.48;
    }
    return sum;
}
float noise3(vec3 p) {
    vec3 i=floor(p),f=fract(p);f=f*f*(3-2*f);
    return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x),mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),
               mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x),mix(hash(i+vec3(0,1,1)),hash(i+1),f.x),f.y),f.z);
}
float fbm3(vec3 p) {
    float sum=0,weight=.5;
    for(int i=0;i<4;i++) {
        sum+=noise3(p)*weight;
        p=p*2.03+vec3(1.7,9.2,3.1);
        weight*=.5;
    }
    return sum;
}
// Point stars on a cubic lattice around the view direction; `density` is the share of cells that hold one.
float stars(vec3 ray,float scale,float density,float time) {
    vec3 p=ray*scale;
    vec3 cell=floor(p);
    float h=hash(cell);
    if(h>density)return 0.;
    vec3 center=vec3(hash(cell+1.7),hash(cell+3.1),hash(cell+5.3))*.6+.2;
    float d=length(fract(p)-center);
    float twinkle=.72+.28*sin(time*(1.5+3*hash(cell+9.4))+h*60);
    float size=.14+.16*h/density;
    // Sharp core plus a soft halo so the brightest stars read at any resolution.
    return (smoothstep(size,size*.25,d)+exp(-d*d*18)*.35)*twinkle*(.3+.7*h/density);
}
vec3 starfield(vec3 ray,float time) {
    float bright=stars(ray,55,.09,time)*1.2+stars(ray*1.9+vec3(4.2,1.3,7.7),90,.06,time*1.3)*.6;
    return vec3(.86,.9,1)*bright*smoothstep(-.06,.08,ray.y);
}
vec3 skyNight(vec3 ray,float time) {
    float elevation=max(ray.y,0);
    vec3 zenith=Sky.rgb*.10+vec3(.004,.006,.014);
    vec3 horizon=Sky.rgb*.28+vec3(.05,.035,.03);
    vec3 color=mix(horizon,zenith,pow(elevation,.5));
    vec3 moon=normalize(vec3(.55,.42,-.72));
    float facing=dot(ray,moon);
    color+=vec3(.86,.9,1)*smoothstep(.9990,.99945,facing)*1.4;
    color+=vec3(.55,.6,.85)*pow(max(facing,0),40)*.22;
    color+=mix(Sky.rgb,vec3(.9,.86,.95),.5)*pow(max(facing,0),8)*.05;
    // Milky Way: a tilted band of hazy fbm with a dark dust lane through its middle.
    vec3 bandNormal=normalize(vec3(.35,.55,.76));
    float band=exp(-pow(dot(ray,bandNormal)*2.6,2));
    float haze=fbm3(ray*3.2+vec3(time*.004,0,0));
    float lane=1-.55*exp(-pow(dot(ray,bandNormal)*9,2));
    color+=mix(Sky.rgb,vec3(.8,.82,.95),.55)*band*lane*(.10+.5*haze*haze)*smoothstep(-.05,.15,ray.y);
    color+=starfield(ray,time)*(1-smoothstep(.998,.9995,facing));
    return color;
}
vec3 skyNebula(vec3 ray,float time) {
    vec3 position=ray*2.2;
    float warp=fbm3(position*.7+vec3(time*.02,0,0));
    position+=(warp-.5)*2;
    float first=fbm3(position*1.1);
    float second=fbm3(position*2.4+4);
    float density=pow(smoothstep(.36,.90,first*.7+second*.3),1.5);
    float hue=fbm3(position*.6+9);
    // The other nebula colors are the sky tint with its hue rolled, so one setting drives them all.
    vec3 secondary=mix(Sky.rgb.brg,vec3(.95,.35,.55),.5);
    vec3 tertiary=mix(Sky.rgb.gbr,vec3(.2,.7,.95),.5);
    vec3 nebula=mix(mix(Sky.rgb,secondary,smoothstep(.25,.5,hue)),tertiary,smoothstep(.5,.72,hue));
    nebula=mix(nebula*.75,nebula*1.8,density);
    vec3 color=vec3(.006,.008,.018);
    color+=nebula*density*1.8;
    // Hot cores where the gas is densest.
    color+=vec3(1,.92,.96)*pow(density,3)*.55;
    color+=mix(Sky.rgb,secondary,.5)*pow(first,3)*.16;
    color+=starfield(ray,time)*(1-density*.7);
    color=color/(1+color*.7);
    color=pow(color,vec3(.9));
    // Keep the gas vivid after tonemapping.
    return mix(vec3(dot(color,vec3(.3333))),color,1.35);
}
vec3 skyClouds(vec3 ray) {
    float elevation=max(ray.y,0);
    vec3 sun=normalize(vec3(-.5,.18,-.8));
    float facing=max(dot(ray,sun),0);
    vec3 zenith=mix(vec3(.055,.13,.29),Sky.rgb*.42,.25);
    vec3 horizon=vec3(.73,.48,.38);
    vec3 color=mix(horizon,zenith,pow(elevation,.38));
    color+=vec3(1,.69,.37)*pow(facing,32)*.18;
    color+=vec3(1,.91,.72)*smoothstep(.9990,.9996,facing)*1.2;
    if(ray.y>0) {
        vec2 plane=ray.xz/(ray.y+.16)*.7+vec2(Screen.z*.008,Screen.z*.003);
        float density=cloudNoise(plane);
        float body=smoothstep(.45,.73,density);
        float lightSample=cloudNoise(plane+sun.xz*.16);
        float silver=clamp((density-lightSample)*5+.55,0,1);
        vec3 cloud=mix(vec3(.23,.25,.36),vec3(1,.83,.67),silver);
        float veil=smoothstep(0,.10,ray.y);
        color=mix(color,cloud,body*veil*.92);
        // A second, finer cloud layer adds depth without ray marching every pixel.
        float wisps=smoothstep(.66,.81,cloudNoise(plane*.65+vec2(15,-7)));
        color=mix(color,vec3(.86,.77,.78),wisps*.24*veil);
    }
    return color;
}
// Heavy layered cloud cover, adapted from the exported storm's dark sky palette.
vec3 stormSky(vec3 ray) {
    float horizon=1.0-smoothstep(-.04,.28,ray.y);
    vec3 base=mix(vec3(.14,.15,.18),vec3(.29,.27,.29),horizon);
    vec2 plane=ray.xz/max(ray.y+.18,.12);
    float lower=cloudNoise(plane*.42+vec2(Screen.z*.015,-Screen.z*.006));
    float upper=cloudNoise(plane*.85+vec2(-Screen.z*.006,Screen.z*.003)+17.0);
    float mass=smoothstep(.29,.65,lower*.72+upper*.28);
    vec3 cloud=mix(vec3(.15,.16,.18),vec3(.32,.30,.32),mass);
    base=mix(base,cloud,.88);
    base+=vec3(.035,.027,.032)*horizon;
    if(Storm.w<.001)return base;
    // Illuminate the cloud bank around the strike, not the entire view.
    vec3 flashDirection=normalize(vec3(Lightning.x-CameraPos.x,
        Lightning.y+65.0-CameraPos.y,Lightning.z-CameraPos.z));
    float facing=max(dot(ray,flashDirection),0.0);
    float cloudFlash=pow(facing,8.0)*smoothstep(-.04,.12,ray.y);
    return mix(base,vec3(.86,.87,.90),Storm.w*.74*cloudFlash);
}
float stormHeight(vec2 xz) {
    ivec2 cell=ivec2(floor(xz))-ivec2(HeightMap.xy);
    if(any(lessThan(cell,ivec2(0))) || any(greaterThanEqual(cell,ivec2(HeightMap.z))))return 1.0e9;
    vec3 encoded=texelFetch(HeightSampler,cell,0).rgb*255.0;
    return floor(encoded.x+.5)*256.0+floor(encoded.y+.5)-64.0-encoded.z/255.0;
}
float stormExposure(vec3 world) {
    return step(stormHeight(world.xz)-.1,world.y);
}
float stormHash12(vec2 p) {
    return daamkyHash(p);
}
float stormDropDensity() {
    return clamp((.10+.36*Storm.y)*LightningFrame.w,0.0,.92);
}
bool stormCellActive(vec2 key,float cycle,float density) {
    return stormHash12(key+vec2(cycle*.731+3.3,cycle*.417+9.1))<density;
}
vec2 stormCellJitter(vec2 key,float cycle) {
    vec2 cycleKey=key+vec2(cycle*.619,cycle*.883);
    return vec2(stormHash12(cycleKey+11.1),stormHash12(cycleKey+23.7))*.84+.08;
}
float stormDrop(vec2 line,vec3 origin,vec3 dir,float horizontal,float sceneDist,vec2 key,float cycle,
                float h1,float period) {
    float t=dot(line-origin.xz,dir.xz)/horizontal;
    if(t<.25 || t>sceneDist)return 0.0;
    float dist=length(origin.xz+dir.xz*t-line);
    float footprint=t*HeightMap.w;
    float width=max(.012,footprint*.7);
    if(dist>width)return 0.0;
    float energy=clamp(.012/width*1.8,.2,1.0);
    float worldY=origin.y+dir.y*t;
    vec2 worldXZ=line-RainWind.xy*worldY;
    if(stormHeight(worldXZ)>worldY)return 0.0;
    float h2=stormHash12(key*1.91+7.3);
    float speed=11.0+h1*6.0;
    float lengthDrop=(.45+h2*.7)*mix(.7,1.3,stormHash12(key+vec2(cycle*.419,cycle*.683)));
    float phase=(worldY+Screen.z*speed+h1*97.0)/period;
    if(floor(phase)!=cycle)return 0.0;
    float along=fract(phase)*period;
    if(along>lengthDrop)return 0.0;
    float shape=smoothstep(0.0,.08,along)*(1.0-smoothstep(lengthDrop*.3,lengthDrop,along));
    float nearFade=smoothstep(.25,.9,t)*(1.0-smoothstep(12.6,18.0,t*sqrt(horizontal)));
    return (1.0-smoothstep(width*.3,width,dist))*shape*energy*nearFade*.55;
}
float stormRain(vec3 ray,float sceneDist) {
    if(Storm.y<.005)return 0.0;
    float density=stormDropDensity();
    if(density<=0.0)return 0.0;
    vec3 origin=CameraPos.xyz;
    // Shear the ray into vertical-rain space. Keep t in real world units so depth
    // occlusion and the landing height still correspond to the actual scene.
    origin.xz+=RainWind.xy*origin.y;
    ray.xz+=RainWind.xy*ray.y;
    float horizontal=dot(ray.xz,ray.xz);
    if(horizontal<1.0e-6)return 0.0;
    vec2 cell=floor(origin.xz);
    vec2 stepDir=sign(ray.xz);
    vec2 invDir=1.0/max(abs(ray.xz),vec2(1.0e-6));
    vec2 nextBoundary=(stepDir*(cell-origin.xz)+stepDir*.5+.5)*invDir;
    float limit=min(sceneDist,18.0/sqrt(horizontal));
    float alpha=0.0;
    float cellT=0.0;
    for(int i=0;i<36;i++) {
        if(cellT>limit || alpha>.95)break;
        vec2 key=mod(cell,1024.0)*vec2(1.0,1.013);
        float h1=stormHash12(key+.37);
        float speed=11.0+h1*6.0;
        float period=3.5+stormHash12(key*.57+13.1)*7.0;
        float centerT=dot(cell+vec2(.5)-origin.xz,ray.xz)/horizontal;
        float centerY=origin.y+ray.y*centerT;
        float baseCycle=floor((centerY+Screen.z*speed+h1*97.0)/period);
        // Nearby cycles can occupy different lanes in the same world cell.
        for(int j=-1;j<=1;j++) {
            float cycle=baseCycle+float(j);
            if(!stormCellActive(key,cycle,density))continue;
            vec2 line=cell+stormCellJitter(key,cycle);
            float drop=stormDrop(line,origin,ray,horizontal,sceneDist,key,cycle,h1,period);
            alpha+=(1.0-alpha)*drop;
        }
        if(nextBoundary.x<nextBoundary.y) {
            cellT=nextBoundary.x;nextBoundary.x+=invDir.x;cell.x+=stepDir.x;
        } else {
            cellT=nextBoundary.y;nextBoundary.y+=invDir.y;cell.y+=stepDir.y;
        }
    }
    return alpha*smoothstep(0.0,.15,Storm.y);
}
float stormSplash(vec3 world,float distanceToEye) {
    if(distanceToEye>15.0 || Storm.y<.01)return 0.0;
    float density=stormDropDensity();
    if(density<=0.0)return 0.0;
    float splash=0.0;
    vec2 baseCell=floor(world.xz+RainWind.xy*world.y);
    for(int z=-1;z<=1;z++)for(int x=-1;x<=1;x++) {
        vec2 cell=baseCell+vec2(float(x),float(z));
        vec2 key=mod(cell,1024.0)*vec2(1.0,1.013);
        float h1=stormHash12(key+.37);
        float h2=stormHash12(key*1.91+7.3);
        float h3=stormHash12(key*.57+13.1);
        float speed=11.0+h1*6.0;
        float period=3.5+h3*7.0;
        float centerY=stormHeight(cell+vec2(.5)-RainWind.xy*world.y);
        float baseCycle=floor((centerY+Screen.z*speed+h1*97.0)/period);
        // Inside this range, float precision keeps every jitter point in its cell.
        // At distant coordinates preserve the original sampling and cycle checks.
        bool sameHeight=dot(RainWind.xy,RainWind.xy)<1.0e-8 && all(lessThan(abs(cell),vec2(1048576.0)));
        for(int j=-1;j<=1;j++) {
            if(sameHeight && j!=0)continue;
            float cycle=baseCycle+float(j);
            if(!stormCellActive(key,cycle,density))continue;
            vec2 lane=cell+stormCellJitter(key,cycle);
            float groundY=sameHeight?centerY:stormHeight(lane-RainWind.xy*world.y);
            if(groundY>1.0e8)continue;
            vec2 impact=lane-RainWind.xy*groundY;
            if(!sameHeight) {
                groundY=stormHeight(impact);
                if(groundY>1.0e8)continue;
                impact=lane-RainWind.xy*groundY;
            }
            if(abs(world.y-groundY)>.3)continue;
            float phase=(groundY+Screen.z*speed+h1*97.0)/period;
            if(floor(phase)!=cycle)continue;
            float age=fract(phase)*period/speed;
            if(age>.48)continue;
            float progress=age/.48;
            float ring=abs(length(world.xz-impact)-progress*.30);
            float thickness=.025+distanceToEye*.004;
            float wave=(1.0-smoothstep(0.0,thickness,ring))*(1.0-progress);
            splash=max(splash,wave*(.7+.3*h2));
        }
    }
    return splash*(1.0-smoothstep(7.0,15.0,distanceToEye));
}
float segmentDistance(vec2 p,vec2 a,vec2 b) {
    vec2 v=b-a;
    return length(p-a-v*clamp(dot(p-a,v)/dot(v,v),0.0,1.0));
}
float boltNoise(float x,float seed) {
    float cell=floor(x);
    float fade=fract(x);
    fade=fade*fade*(3.0-2.0*fade);
    return mix(hash(vec3(cell,seed,5.0)),hash(vec3(cell+1.0,seed,5.0)),fade)*2.0-1.0;
}
vec2 boltPoint(int index,float count) {
    float i=float(index);
    float seed=Lightning.w;
    float progress=i/count;
    float broad=boltNoise(i*.13,seed)*mix(2.5,6.5,hash(vec3(seed,1.0,4.0)));
    float middle=boltNoise(i*.46,seed+7.0)*1.5;
    float detail=(hash(vec3(i,seed,7.0))-.5)*.8;
    float lean=(hash(vec3(seed,3.0,7.0))-.5)*i*.85;
    float arc=sin(progress*3.14159)*(hash(vec3(seed,13.0,2.0))-.5)*15.0;
    float top=mix(56.0,86.0,hash(vec3(seed,5.0,11.0)));
    return vec2(broad+middle+detail+lean+arc,top*(1.0-progress));
}
vec3 stormBolt(vec3 ray) {
    if(Storm.w<.001 || LightningFrame.z>.62)return vec3(0.0);
    vec2 normal=LightningFrame.xy;
    float denom=dot(ray.xz,normal);
    if(denom<.03)return vec3(0.0);
    float t=dot(Lightning.xz-CameraPos.xz,normal)/denom;
    if(t<1.0 || t>180.0)return vec3(0.0);
    vec3 world=CameraPos.xyz+ray*t;
    vec2 right=vec2(-normal.y,normal.x);
    vec2 p=vec2(dot(world.xz-Lightning.xz,right),world.y-Lightning.y);
    float cloudBase=mix(56.0,86.0,hash(vec3(Lightning.w,5.0,11.0)));
    // Above the cloud veil the final bolt contribution is exactly zero.
    if(p.y>=cloudBase*.98)return vec3(0.0);
    int count=18+int(floor(hash(vec3(Lightning.w,17.0,3.0))*10.0));
    float age=LightningFrame.z;
    float reveal=age<.16 ? clamp(age/.16*float(count),0.0,float(count)) : float(count);
    float distanceToBolt=10.0;
    for(int i=0;i<28;i++) {
        if(i>=count || float(i)>=reveal)break;
        vec2 a=boltPoint(i,float(count)),b=boltPoint(i+1,float(count));
        b=mix(a,b,clamp(reveal-float(i),0.0,1.0));
        distanceToBolt=min(distanceToBolt,segmentDistance(p,a,b));
        if(age>=.16 && i>2 && i<count-2 && hash(vec3(float(i),Lightning.w,23.0))>.79) {
            float side=hash(vec3(float(i),Lightning.w,3.0))>.5?1.0:-1.0;
            float extent=2.5+hash(vec3(float(i),Lightning.w,9.0))*5.5;
            vec2 branch=a+vec2(side*extent,-2.0-extent*.25);
            vec2 tip=branch+vec2(side*extent*.65,-2.5-extent*.4);
            distanceToBolt=min(distanceToBolt,segmentDistance(p,a,branch)*1.55);
            distanceToBolt=min(distanceToBolt,segmentDistance(p,branch,tip)*2.1);
        }
    }
    float pixelWidth=max(.04,t*HeightMap.w);
    float core=1.0-smoothstep(pixelWidth*.25,pixelWidth*1.15,distanceToBolt);
    float halo=exp(-distanceToBolt/(pixelWidth*4.0))*.78
        +exp(-distanceToBolt/(pixelWidth*15.0))*.23
        +exp(-distanceToBolt/(pixelWidth*42.0))*.045;
    float cloudVeil=1.0-smoothstep(cloudBase*.72,cloudBase*.98,p.y);
    float brightness=Storm.w*(age<.16 ? .55 : 1.3)*cloudVeil;
    return (vec3(1.0,.99,.97)*core*1.85+vec3(.86,.88,.94)*halo)*brightness;
}
// Sky.a: 0 = vanilla, 1 = clouds, 2 = stars, 3 = nebula, 4..7 = ShaderSky modes.
vec3 sky(vec3 ray) {
    int mode=int(Sky.a+.5);
    if(mode>=4) {
        vec4 projected=VP*vec4(ray,0.0);
        vec2 coord=projected.w>1.0e-5?projected.xy/projected.w*.5+.5:vec2(.5,.95);
        return texture(ImportedSkySampler,clamp(coord,vec2(.001),vec2(.999))).rgb;
    }
    if(mode==2)return skyNight(ray,Screen.z);
    if(mode==3)return skyNebula(ray,Screen.z);
    return skyClouds(ray);
}
vec3 roughReflection(vec2 coord,float travel) {
    // Keep the reflected image tied to the actual SSR hit. The former
    // radial neighbourhood blur stretched objects into spokes at steep
    // downward camera angles.
    return texture(SceneSampler,clamp(coord,Screen.xy,vec2(1)-Screen.xy)).rgb;
}
vec3 winterCover(vec3 color,vec3 world,vec3 normal,vec3 viewDir) {
    float amount=WinterParams.y;
    // Sample just inside the visible face, so an exposed edge uses its own
    // column rather than the lower block on the other side of the boundary.
    float surface=stormHeight(world.xz-normal.xz*.035);
    float belowTop=surface-world.y;
    bool mapped=surface<1.0e8;
    float top=smoothstep(.55,.94,normal.y);
    top*=mapped ? 1.0-smoothstep(.07,.20,abs(belowTop)):1.0;
    if(top<=0.0 && abs(normal.y)>=.65)return color;
    float drift=noise(world.xz*.62+vec2(7.3,2.1));
    float edgeNoise=noise(world.xz*5.2+vec2(13.1,4.7));
    float edgeDetail=noise(world.xz*17.0);
    float lipDepth=.045+.105*edgeNoise+.035*edgeDetail+.025*drift;
    float lip=mapped ? (1.0-smoothstep(lipDepth-.014,lipDepth+.020,belowTop))
            *smoothstep(-.035,.005,belowTop):0.0;
    lip*=1.0-smoothstep(.25,.65,abs(normal.y));
    float cover=max(top,lip);
    if(cover<.001)return color;
    float lum=dot(color,vec3(.2126,.7152,.0722));
    float light=.64+.35*smoothstep(.015,.70,lum);
    float powder=noise(world.xz*9.0+vec2(3.7,19.1));
    // Filter the finest grain as its world footprint grows toward the horizon.
    float detail=1.0-smoothstep(.018,.09,max(length(dFdx(world)),length(dFdy(world))));
    float grain=(noise(world.xz*48.0)-.5)*.035*detail;
    float softness=.94+.045*drift+.025*powder+grain;
    vec3 tint=mix(vec3(.79,.86,.94),vec3(.98,.985,1.0),light)*softness;
    tint*=mix(.86,1.0,top);
    float coverage=(1.0-exp(-amount*3.8))*(.94+.06*drift);
    vec3 result=mix(color,tint,clamp(cover*coverage,0.0,1.0));
    vec3 halfVector=normalize(normalize(vec3(.45,.75,-.4))+viewDir);
    float sparkle=pow(max(dot(normal,halfVector),0.0),44.0)
            *smoothstep(.78,.91,noise(world.xz*31.0))*detail;
    return result+vec3(.055,.065,.08)*sparkle*top*coverage;
}
void main() {
    vec3 original=texture(SceneSampler,uv).rgb;
    float depth=texture(DepthSampler,uv).r;
    vec3 skyRay=normalize(positionAt(uv,.00001));
    // Minecraft's distant sky dome can write depth. Treat its high, far pixels
    // as sky too, so the storm atmosphere does not leave a visible dome edge.
    bool stormDome=Storm.x>.001 && depth>=.000001 && skyRay.y>.06 && length(positionAt(uv,depth))>96.0;
    if(depth<.000001 || stormDome) {
        vec3 ray=skyRay;
        vec3 col=Storm.x>.001 ? stormSky(ray):WinterParams.x<-.5 ? sakuraSky(ray,Screen.z):Sky.a>.5 ? sky(ray):original;
        if(Storm.x>.001) {
            col=mix(original,col,Storm.x);
            col=mix(col,vec3(.76,.79,.82),stormRain(ray,1000.0));
            col+=stormBolt(ray);
        }
        finalColor=vec4(col,1);
        return;
    }
    // With only sky or fog enabled the world color is unchanged; the later fog
    // pass still runs, so avoid five depth lookups and normal reconstruction.
    if(Effects.y<=.001 && WinterParams.x<=.5 && Storm.x<=.001 && Storm.y<=.001 && Storm.z<=.001) {
        finalColor=vec4(WinterParams.x<-.5?sakuraWorld(original):original,1);
        return;
    }
    vec3 p=positionAt(uv,depth);
    float distanceToEye=length(p);
    vec3 normal=vec3(0.0);
    if(Effects.y>.001 || WinterParams.y>.001 || Storm.z>.001 || Storm.y>.001) {
        vec2 uvLeft=uv-vec2(Screen.x,0),uvRight=uv+vec2(Screen.x,0);
        vec2 uvDown=uv-vec2(0,Screen.y),uvUp=uv+vec2(0,Screen.y);
        float depthLeft=texture(DepthSampler,uvLeft).r;
        float depthRight=texture(DepthSampler,uvRight).r;
        float depthDown=texture(DepthSampler,uvDown).r;
        float depthUp=texture(DepthSampler,uvUp).r;
        // A sky sample is depth zero. Reconstructing it at the near plane
        // creates an enormous tangent at the bottom edge and bends the whole
        // ground reflection into a radial smear. Use only real scene samples;
        // derivatives are the last-resort edge fallback.
        vec3 left=positionAt(uvLeft,max(depthLeft,.000001));
        vec3 right=positionAt(uvRight,max(depthRight,.000001));
        vec3 down=positionAt(uvDown,max(depthDown,.000001));
        vec3 up=positionAt(uvUp,max(depthUp,.000001));
        vec3 dx=depthLeft>.000001 && depthRight>.000001
                ? (distance(left,p)<distance(right,p) ? p-left:right-p)
                : depthLeft>.000001 ? p-left
                : depthRight>.000001 ? right-p : dFdx(p);
        vec3 dy=depthDown>.000001 && depthUp>.000001
                ? (distance(down,p)<distance(up,p) ? p-down:up-p)
                : depthDown>.000001 ? p-down
                : depthUp>.000001 ? up-p : dFdy(p);
        normal=normalize(cross(dx,dy));
        if(dot(normal,-p)<0)normal=-normal;
    }
    vec3 worldPos=p+CameraPos.xyz;
    float stormOpen=Storm.x>.001 || Storm.z>.001 ? stormExposure(worldPos) : 1.0;
    vec3 color=original;
    if(Storm.x>.001) {
        float fogAmount=Fog.a>.001?smoothstep(12.0,120.0,distanceToEye)*Storm.x:0.0;
        vec3 haze=mix(vec3(.17,.18,.19),vec3(.40,.39,.41),clamp(1.0-abs(p.y)/80.0,0.0,1.0));
        color=mix(color,haze,fogAmount*.76);
    }
    // The normal already separates horizontal surfaces from walls. Do not gate
    // it by the reconstructed pixel footprint: close to the horizon that
    // footprint grows non-linearly and used to cut reflections off in a band.
    if(Effects.y>.001 && normal.y>.82 && stormOpen>.5) {
        vec3 direction=reflect(normalize(p),normal);
        vec3 start=p+normal*.045;
        vec2 hitCoord=vec2(0.0);
        float hitTravel=0.0,hitEdge=0.0;
        float previousTravel=.05,previousDelta=1;
        for(int i=1;i<=48;i++) {
            float travel=.10*float(i)+.022*float(i*i);
            vec3 point=start+direction*travel;
            // Project the actual sample point. Keeping the homogeneous divide
            // tied to that point avoids false screen-space hits at steep view
            // angles (the source of the radial streaks near the bottom edge).
            vec4 projected=VP*vec4(point,1.0);
            if(projected.w<=0)break;
            vec2 coord=projected.xy/projected.w*.5+.5;
            if(any(lessThan(coord,vec2(.002))) || any(greaterThan(coord,vec2(.998))))break;
            float sceneDepth=texture(DepthSampler,coord).r;
            if(sceneDepth<.000001){previousTravel=travel;previousDelta=1;continue;}
            vec3 scenePoint=positionAt(coord,sceneDepth);
            // Compare depth along the reflected ray, rather than radial
            // distance from the camera. Radial distance treats unrelated
            // points on the same sphere as hits and creates circular streaks.
            float delta=dot(scenePoint-point,direction);
            if(delta<0 && previousDelta>0 && travel>.25) {
                float lo=previousTravel,hi=travel;
                for(int j=0;j<5;j++) {
                    float middle=(lo+hi)*.5;
                    vec3 samplePoint=start+direction*middle;
                    vec4 clip=VP*vec4(samplePoint,1.0);
                    coord=clip.xy/clip.w*.5+.5;
                    float d=texture(DepthSampler,coord).r;
                    if(d>0.000001) {
                        vec3 actual=positionAt(coord,d);
                        if(dot(actual-samplePoint,direction)<0) {
                            hi=middle;
                            continue;
                        }
                    }
                    lo=middle;
                }
                float hitDepth=texture(DepthSampler,coord).r;
                vec3 refinedPoint=start+direction*((lo+hi)*.5);
                vec3 visiblePoint=positionAt(coord,hitDepth);
                float error=length(visiblePoint-refinedPoint);
                if(hitDepth>.000001 && error<.35) {
                    float edge=smoothstep(0,.035,min(min(coord.x,coord.y),min(1-coord.x,1-coord.y)));
                    hitCoord=coord;hitTravel=(lo+hi)*.5;hitEdge=edge;break;
                }
            }
            previousDelta=delta;previousTravel=travel;
        }
        // Use a validated scene hit for nearby blocks and entities. The hit
        // is accepted only after the depth refinement above, which prevents
        // the old radial streaks at the lower edge of the screen. Imported
        // SkyShader textures are never used as the ground reflection.
        vec3 reflected=original;
        if(hitTravel>.0) {
            reflected=roughReflection(hitCoord,hitTravel);
        } else if(Storm.x>.001) {
            reflected=stormSky(direction);
        } else if(Sky.a>.5 && Sky.a<4.0) {
            reflected=sky(direction);
        }
        float cosine=max(0,dot(normal,-normalize(p)));
        float f0=clamp(Effects.w,.04,.9);
        float fresnel=f0+(1-f0)*pow(1-cosine,5);
        float reflectance=Effects.y*fresnel*(1-Effects.z*.45);
        vec3 diffuseLinear=pow(max(original,vec3(0)),vec3(2.2));
        vec3 specularLinear=pow(max(reflected,vec3(0)),vec3(2.2));
        color=pow(mix(diffuseLinear,specularLinear,reflectance),vec3(1.0/2.2));
    }
    if(WinterParams.x > .5) {
        vec3 worldPos = p + CameraPos.xyz;
        if(WinterParams.y > .001) {
            color=winterCover(color,worldPos,normal,-normalize(p));
        }
    }
    if(Storm.z>.001 && normal.y>.75 && stormOpen>.5) {
        float wet=Storm.z*smoothstep(.75,.96,normal.y)*stormOpen;
        float luminance=dot(color,vec3(.2126,.7152,.0722));
        color=mix(color,max(mix(vec3(luminance),color,1.18),vec3(0.0))*.63,wet*.65);
        vec3 reflected=stormSky(reflect(normalize(p),normal));
        float fresnel=.04+.96*pow(1.0-max(dot(normal,-normalize(p)),0.0),5.0);
        color=mix(color,reflected,clamp(wet*fresnel*.75,0.0,.65));
    }
    if(Storm.y>.001 && normal.y>.82 && stormOpen>.5) {
        color+=vec3(.58,.63,.70)*stormSplash(worldPos,distanceToEye)*Storm.y*stormOpen*.85;
    }
    if(Storm.x>.001) {
        color=mix(color,vec3(.76,.79,.82),stormRain(normalize(p),distanceToEye));
        float luma=dot(color,vec3(.2126,.7152,.0722));
        color=mix(vec3(luma),color,.70*Storm.x+1.0*(1.0-Storm.x));
        color=mix(color,color*vec3(.87,.95,.95),Storm.x*.24);
    }
    if(WinterParams.x<-.5)color=sakuraWorld(color);
    finalColor=vec4(color,1);
}
