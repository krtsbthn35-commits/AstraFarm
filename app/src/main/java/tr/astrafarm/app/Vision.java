package tr.astrafarm.app;

/** All coordinates refer to the 1536 by 709 landscape layout. No images are persisted. */
final class Vision {
    interface Pixels { int pixel(int x, int y); }
    private Pixels pixels;
    private final int width, height;
    final int hp, xp, nearbyDots, nameBands;
    final boolean hud, menu, enemies;
    final int[] terrain = new int[24*24];

    private int at(int x,int y) {
        return pixels.pixel(Math.min(width-1,(int)((x+.5)*width/1536)),
                            Math.min(height-1,(int)((y+.5)*height/709)));
    }
    private static int r(int c){return (c>>>16)&255;}
    private static int g(int c){return (c>>>8)&255;}
    private static int b(int c){return c&255;}
    private static boolean red(int c){
        return r(c)>128 && r(c)>g(c)*2 && r(c)>b(c)*2 && g(c)<78;
    }
    private static boolean ink(int c){
        return Math.min(r(c),Math.min(g(c),b(c)))>82 && Math.abs(r(c)-b(c))<52;
    }
    private int whiteCount(int x1,int y1,int x2,int y2){
        int n=0;
        for(int x=x1;x<x2;x++)for(int y=y1;y<y2;y++)if(ink(at(x,y)))n++;
        return n;
    }
    private boolean openPanel(int x,int y,int length) {
        int n=0;
        for(int i=0;i<length;i+=2)for(int j=0;j<14;j+=2){
            int c=at(x+i,y+j);
            if(r(c)>52&&r(c)<148&&g(c)<65&&b(c)<44&&r(c)>1.75*g(c))n++;
        }
        return n>length*1.65;
    }
    Vision(Pixels p,int w,int h,Point left,Point right) {
        pixels=p;width=w;height=h;
        int mp=0,frame=0;
        for(int x=98;x<220;x+=2){
            int c=at(x,41);
            if(b(c)>85&&b(c)>r(c)+40&&b(c)>g(c)+18)mp++;
            int f=at(x,50);
            if(r(f)>115&&r(f)>b(f)+42&&g(f)>75)frame++;
        }
        hud=Math.abs(w/(double)h-1536./709)<.09 && whiteCount(234,65,260,78)>53 && (mp>8||frame>21);
        menu=openPanel(1294,198,174)||openPanel(132,109,184);
        int start=96,end=222,y0=24,y1=24;
        if(left!=null&&right!=null){
            start=Math.round(left.x*1536);end=Math.round(right.x*1536);
            y0=Math.round(left.y*709);y1=Math.round(right.y*709);
        }
        int lit=0, dark=0;
        if(start>=0&&end<=1536&&end-start>=20&&Math.min(y0,y1)>=6&&Math.max(y0,y1)<703){
            for(int i=0;i<100;i++){
                double f=(i+.5)/100;
                int x=(int)(start+(end-start)*f), y=(int)Math.round(y0+(y1-y0)*f);
                int bright=0;
                for(int d=-4;d<=4;d++){
                    int c=at(x,y+d);
                    if(r(c)>172&&r(c)-g(c)>52&&r(c)-b(c)>46)bright++;
                }
                if(bright>=2){if(dark>=4)break;lit=i+1;dark=0;}else dark++;
            }
        }
        hp=lit;
        xp=hud?readXp():-1;
        int dots=0,bands=0;
        for(int x=1411;x<=1451;x++)for(int y=86;y<=126;y++)
            if((x-1431)*(x-1431)+(y-106)*(y-106)<400&&red(at(x,y)))dots++;
        for(int y=165;y<510;y+=8){
            int count=0,occupied=0;
            for(int x=460;x<1075;x+=22){
                int hits=0;
                for(int j=0;j<8;j+=2)for(int k=0;k<22;k+=2)if(red(at(x+k,y+j)))hits++;
                if(hits>=2){occupied++;count+=hits;}
            }
            if(occupied>=3&&count>=12)bands++;
        }
        nearbyDots=dots;nameBands=bands;
        enemies=hud&&!menu&&(dots>=14||bands>=3);
        for(int i=0;i<terrain.length;i++){
            int dx=(i%24)*4-46,dy=(i/24)*4-46;
            int c=at(1431+dx,106+dy);
            terrain[i]=(red(c)||dx*dx+dy*dy<130)?-1:(r(c)+g(c)*2+b(c))/4;
        }
        pixels=null;
    }
    static int motion(int[] a,int[] b){
        if(a==null||b==null||a.length!=b.length)return -1;
        int changes=0,n=0;
        for(int i=0;i<a.length;i++)if(a[i]>=0&&b[i]>=0){n++;if(Math.abs(a[i]-b[i])>19)changes++;}
        return n<200?-1:1000*changes/n;
    }

    // Seven-column glyphs represented by row bit masks. Reject uncertain readings.
    private static final int[][] FONT={
        {60,62,67,67,67,67,67,67,67,126,60},
        {8,12,28,108,12,12,12,12,12,12,8},
        {60,62,67,3,3,6,8,16,48,112,126},
        {60,126,67,3,6,28,3,3,67,126,60},
        {6,14,14,22,38,70,127,127,6,6,6},
        {62,62,48,64,124,126,3,3,67,126,60},
        {60,62,65,64,124,126,67,67,67,126,60},
        {127,127,3,6,6,12,12,24,24,48,48},
        {60,62,67,67,60,62,67,67,67,126,60},
        {60,62,67,67,67,35,63,3,67,126,60}
    };
    private int digit(int origin){
        int best=99,second=99,id=-1;
        for(int d=0;d<10;d++){
            int score=99;
            for(int offset=-1;offset<=1;offset++){
                int errors=0;
                for(int y=0;y<11;y++){
                    int row=0;
                    for(int x=0;x<7;x++)row=(row<<1)|(ink(at(origin+x+offset,66+y))?1:0);
                    errors+=Integer.bitCount(row^FONT[d][y]);
                }
                score=Math.min(score,errors);
            }
            if(score<best){second=best;best=score;id=d;}
            else if(score<second)second=score;
        }
        return best<=22&&second-best>=2?id:-1;
    }
    private int readXp(){
        boolean two=whiteCount(300,66,307,77)>10;
        int first=digit(268),units=two?digit(276):0,last=digit(two?287:279);
        if(first<0||units<0||last<0||whiteCount(two?295:287,66,two?307:299,77)<16)return -1;
        return (two?first*100+units*10:first*10)+last;
    }
}
