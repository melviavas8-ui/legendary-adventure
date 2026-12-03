// A very light warm grade; the cherry models carry the pink, not every world texture.
vec3 sakuraWorld(vec3 color) {
    float light=dot(color,vec3(.2126,.7152,.0722));
    return color*vec3(1.025,.99,1.02)+vec3(.004,.001,.003)*smoothstep(.08,.8,light);
}
float sakuraCloudNoise(vec2 p) {
    vec2 cell=floor(p),f=fract(p);
    f=f*f*(3.0-2.0*f);
    return mix(mix(daamkyHash(vec3(cell,1)),daamkyHash(vec3(cell+vec2(1,0),1)),f.x),
               mix(daamkyHash(vec3(cell+vec2(0,1),1)),daamkyHash(vec3(cell+1,1)),f.x),f.y);
}
vec3 sakuraSky(vec3 ray,float time) {
    vec3 color=mix(vec3(.98,.73,.82),vec3(.63,.40,.66),pow(max(ray.y,0.0),.55));
    vec3 sun=normalize(vec3(-.5,.32,-.8));
    float facing=max(dot(ray,sun),0.0);
    color+=vec3(1.0,.80,.69)*pow(facing,36.0)*.22;
    color=mix(color,vec3(1.0,.94,.84),smoothstep(.9990,.9995,facing));
    if(ray.y>.01) {
        vec2 plane=ray.xz/(ray.y+.22)*1.4+vec2(time*.012,time*.004);
        float cloud=sakuraCloudNoise(plane)*.57+sakuraCloudNoise(plane*2.1)*.28+sakuraCloudNoise(plane*4.3)*.15;
        float mask=smoothstep(.48,.72,cloud)*smoothstep(.01,.16,ray.y);
        color=mix(color,vec3(1.0,.91,.94),mask*.72);
    }
    return color;
}
