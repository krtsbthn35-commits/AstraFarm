package tr.astrafarm.app;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Bitmap;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A single frame at a time. Pixel access stays off the UI thread. */
final class FrameReader {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler ui=new Handler(Looper.getMainLooper());
    interface Result { void finish(Vision sample); }
    void close(){worker.shutdown();}
    void read(AccessibilityService service,int width,int height,Point left,Point right,Result result){
        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY,worker,new AccessibilityService.TakeScreenshotCallback(){
                @Override public void onFailure(int error){ui.post(()->result.finish(null));}
                @Override public void onSuccess(AccessibilityService.ScreenshotResult screen){
                    Bitmap hw=null,sw=null;
                    Vision sample=null;
                    try(HardwareBuffer buffer=screen.getHardwareBuffer()){
                        hw=Bitmap.wrapHardwareBuffer(buffer,screen.getColorSpace());
                        if(hw!=null&&hw.getWidth()==width&&hw.getHeight()==height){
                            sw=hw.copy(Bitmap.Config.ARGB_8888,false);
                            if(sw!=null)sample=new Vision(sw::getPixel,width,height,left,right);
                        }
                    }catch(RuntimeException ignored){
                        sample=null;
                    }finally{
                        if(sw!=null)sw.recycle();
                        if(hw!=null)hw.recycle();
                    }
                    final Vision snapshot=sample;
                    ui.post(()->result.finish(snapshot));
                }
            });
        }catch(RuntimeException e){result.finish(null);}
    }
}
