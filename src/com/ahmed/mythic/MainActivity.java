package com.ahmed.mythic;
import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
public class MainActivity extends Activity {
  GameView gv;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    gv = new GameView(this);
    setContentView(gv);
    gv.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
  }
  @Override protected void onPause(){ super.onPause(); gv.paused=true; }
  @Override protected void onResume(){ super.onResume(); gv.paused=false; gv.last=0; gv.postInvalidateOnAnimation(); }
}
