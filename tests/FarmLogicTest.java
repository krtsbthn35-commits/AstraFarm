package tr.astrafarm.app;
public final class FarmLogicTest {
    private static int checks;
    private static void eq(long a,long b){checks++;if(a!=b)throw new AssertionError(a+" != "+b);}
    private static void yes(boolean v){checks++;if(!v)throw new AssertionError("Expected true");}
    public static void main(String[] args){
        eq(FarmLogic.nextRoom(0),1);eq(FarmLogic.nextRoom(1),2);eq(FarmLogic.nextRoom(2),0);
        eq(FarmLogic.nextSkill(100,new long[]{120,80,40,0},new boolean[]{true,true,true,false}),2);
        eq(FarmLogic.nextSkill(10,new long[]{20},new boolean[]{true}),-1);
        eq(FarmLogic.nextSkill(100,new long[]{0},new boolean[]{false}),-1);
        eq(FarmLogic.nextSkill(100,new long[]{80,80},new boolean[]{true,true}),0);
        eq(FarmLogic.cooldownMs(1),2000);eq(FarmLogic.cooldownMs(20),20000);eq(FarmLogic.cooldownMs(999),180000);
        eq(FarmLogic.roomMs(0),10000);eq(FarmLogic.roomMs(999),300000);
        yes(FarmLogic.routeComplete(new int[]{1,3,7}));yes(!FarmLogic.routeComplete(new int[]{1,0,1}));yes(!FarmLogic.routeComplete(new int[]{1,1}));
        yes(FarmLogic.canContinue(true,true,false,true));yes(!FarmLogic.canContinue(false,true,false,true));yes(!FarmLogic.canContinue(true,false,false,true));yes(!FarmLogic.canContinue(true,true,true,true));yes(!FarmLogic.canContinue(true,true,false,false));
        RouteStep s=new RouteStep(java.util.List.of(new Point(.2f,.7f)),500,1000);yes(s.valid());eq(s.durationMs,500);eq(s.delayMs,1000);
        RouteStep bad=new RouteStep(java.util.List.of(new Point(Float.NaN,0)),0,100000);yes(!bad.valid());eq(bad.durationMs,50);eq(bad.delayMs,60000);
        yes(!new RouteStep(java.util.List.of(),100,0).valid());
        System.out.println("PASS: "+checks+" checks");
    }
}
