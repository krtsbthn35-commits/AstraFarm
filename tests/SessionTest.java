package tr.astrafarm.app;
import java.util.Arrays;

public final class SessionTest {
    private static int n;
    private static void test(boolean b){if(!b)throw new AssertionError("case "+(n+1));n++;}
    private static Vision frame(int hp,boolean dots,boolean menu) {
        return new Vision((x,y)->{
            if(x>=235&&x<259&&y>65&&y<76)return 0xffffff;
            if(y==41&&x>=97&&x<220)return 0x2068df;
            if(y>=20&&y<=28&&x<96+hp*1.26)return 0xe56560;
            if(y>=20&&y<=28)return 0x742221;
            if(dots&&x>=1425&&x<1432&&y>99&&y<110)return 0xed1508;
            if(menu&&x>1293&&x<1470&&y>=198&&y<212)return 0x621908;
            return 0x353533;
        },1536,709,null,null);
    }
    public static void main(String[] args){
        Session s=new Session();
        Vision clear=frame(100,false,false), busy=frame(67,true,false);
        test(clear.hud&&!clear.menu&&!clear.enemies&&clear.hp==100);
        test(busy.enemies&&Math.abs(busy.hp-67)<=1);
        test(s.observe(0,clear,22)==null);
        test(s.observe(2000,clear,22)==null);
        test(!s.leave(9000,35000));
        s.observe(4000,clear,22);
        test(!s.leave(8000,35000));test(s.leave(9200,35000));
        s.observe(6000,busy,22);test(!s.leave(13000,35000));
        test(!s.timeout(54000,35000)&&s.timeout(55000,35000));
        test(s.observe(7000,frame(19,true,false),22).contains("Düşük"));
        test(s.observe(8000,frame(0,true,false),22).contains("ölüm"));
        test(s.observe(9000,frame(99,true,true),22).contains("açık"));
        test(s.observe(10000,new Vision((x,y)->0,1536,709,null,null),22).contains("HUD"));
        test(Session.device(true,55,15,350,42,0)==null);
        test(Session.device(false,55,15,350,42,0).contains("bağlantı"));
        test(Session.device(true,15,15,350,42,0).contains("Pil"));
        test(Session.device(true,55,15,420,42,0).contains("ısındı"));
        test(Session.device(true,55,15,350,42,3).contains("ısındı"));
        int[] a=new int[576],b=new int[576];Arrays.fill(b,52);
        test(Vision.motion(a,a)==0&&Vision.motion(a,b)==1000);
        s.terrain=a;s.movement(a);test(s.arrival()==0);
        s.movement(a);test(s.arrival()==-1);s.newRoom();
        s.terrain=b;s.movement(a);test(s.arrival()==1);
        s=new Session();s.accept(0,291);s.accept(1700,291);test(s.lastXp==291);
        s.accept(3400,859);s.accept(5100,859);test(s.lastXp==291);
        for(int i=1;i<=36;i++)s.accept(5100+i*1700,291+i/4);
        test(s.gain==9&&s.xpLine(66500).contains("puan/sa"));
        test(s.xpLine(90000).contains("okunuyor"));
        s=new Session();s.accept(0,999);s.accept(1600,999);s.accept(3200,1);s.accept(4800,1);
        test(s.gain==2&&s.lastXp==1);
        System.out.println("PASS: "+n+" session, vision and device checks");
    }
}
