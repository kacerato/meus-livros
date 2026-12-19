package br.com.meuslivros.app;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.webkit.*;
import android.net.Uri;
import android.graphics.Color;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.Window;
import android.graphics.Rect;
import android.os.Build;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
 static final String HOST = "appassets.androidplatform.net";
 static final int MAX = 2 * 1024 * 1024;
 static final int IMPORT = 1, EXPORT = 2;
 WebView view; String pending;
 boolean keyboard;
 int safeTop,safeRight,safeBottom,safeLeft, keyboardBottom;
 final int background=Color.rgb(232,246,255);
 void enterImmersive(){
  Window w=getWindow();
  if(Build.VERSION.SDK_INT>=30){
   WindowInsetsController controller=w.getInsetsController();
   if(controller!=null){
    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    controller.setSystemBarsAppearance(WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
      |WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
      WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
    if(!keyboard) controller.hide(WindowInsets.Type.systemBars());
   }
  }else{
   view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
     | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN
     | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
  }
 }
 @Override public void onWindowFocusChanged(boolean focused){
  super.onWindowFocusChanged(focused);
  if(focused && view!=null) enterImmersive();
 }
 String dp(int px){return Float.toString(px/getResources().getDisplayMetrics().density)+"px";}
 void pushInsets(){
  if(view==null)return;
  String script="(()=>{const s=document.documentElement?.style;if(!s)return;"
   +"s.setProperty('--app-safe-top','"+dp(safeTop)+"');"
   +"s.setProperty('--app-safe-right','"+dp(safeRight)+"');"
   +"s.setProperty('--app-safe-bottom','"+dp(safeBottom)+"');"
   +"s.setProperty('--app-safe-left','"+dp(safeLeft)+"');"
   +"s.setProperty('--app-ime-bottom','"+dp(keyboardBottom)+"');"
   +"document.documentElement.dataset.appIme="+(keyboard?"'visible'":"'hidden'")+";})()";
  view.evaluateJavascript(script,null);
 }
 boolean local(Uri uri) { return "https".equals(uri.getScheme()) && HOST.equals(uri.getHost()) && uri.getPort()==-1 && uri.getUserInfo()==null; }
 boolean remote(Uri uri) {
  return "https".equals(uri.getScheme()) && uri.getPort()==-1 && uri.getUserInfo()==null &&
       ("covers.openlibrary.org".equals(uri.getHost()) || "openlibrary.org".equals(uri.getHost()));
 }
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  if(state!=null) pending=state.getString("backup");
  Window w=getWindow();
  w.setStatusBarColor(Color.TRANSPARENT); w.setNavigationBarColor(Color.TRANSPARENT);
  w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
  if(Build.VERSION.SDK_INT>=30)w.setDecorFitsSystemWindows(false);
  if(Build.VERSION.SDK_INT>=29){w.setNavigationBarContrastEnforced(false);w.setStatusBarContrastEnforced(false);}
  if(Build.VERSION.SDK_INT>=28){
   WindowManager.LayoutParams params=w.getAttributes();
   params.layoutInDisplayCutoutMode=Build.VERSION.SDK_INT>=30
    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
   w.setAttributes(params);
  }
  view=new WebView(this); view.setBackgroundColor(background);
  WebSettings settings=view.getSettings();
  settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
  view.getSettings().setUserAgentString(settings.getUserAgentString()+" MeusLivrosAndroid/1.0.1");
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  view.addJavascriptInterface(new Backup(), "AndroidBackup");
  view.setWebViewClient(new WebViewClient(){
   @Override public void onPageFinished(WebView v,String url){pushInsets();}
   @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {return !local(r.getUrl());}
   @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
    Uri u=r.getUrl();
    if(!local(u)) return remote(u) && !r.isForMainFrame() ? null : error(403,"Forbidden");
    String p=u.getPath();
    if(p==null || "/".equals(p)) p="/index.html";
    if(!p.matches("/[a-zA-Z0-9/_\\-.]+") || p.contains(".."))return error(404,"Not Found");
    try {
     String mime=URLConnectionMime.guess(p);
     Map<String,String> headers=new HashMap<>();
     headers.put("Content-Security-Policy","default-src 'self'; img-src 'self' https://covers.openlibrary.org data:; connect-src 'self' https://openlibrary.org; script-src 'self'; style-src 'self' 'unsafe-inline'; object-src 'none'; frame-src 'none'; base-uri 'none'; form-action 'none'");
     headers.put("X-Content-Type-Options","nosniff");
     return new WebResourceResponse(mime,mime.startsWith("text/")||mime.equals("image/svg+xml") ? "UTF-8" : null,200,"OK",headers,getAssets().open("web"+p));
    } catch(IOException e){return error(404,"Not Found");}
   }
  });
  setContentView(view);
  view.setOnApplyWindowInsetsListener((v,insets)->{
   boolean wasKeyboard=keyboard;
   if(Build.VERSION.SDK_INT>=30){
    android.graphics.Insets bounds=insets.getInsets(WindowInsets.Type.displayCutout());
    safeLeft=bounds.left;safeTop=bounds.top;safeRight=bounds.right;safeBottom=bounds.bottom;
    keyboard=insets.isVisible(WindowInsets.Type.ime());
    keyboardBottom=keyboard ? insets.getInsets(WindowInsets.Type.ime()).bottom:0;
   }else if(Build.VERSION.SDK_INT>=28 && insets.getDisplayCutout()!=null){
    android.view.DisplayCutout cutout=insets.getDisplayCutout();
    safeLeft=cutout.getSafeInsetLeft();safeTop=cutout.getSafeInsetTop();
    safeRight=cutout.getSafeInsetRight();safeBottom=cutout.getSafeInsetBottom();
   }
   if(wasKeyboard&&!keyboard)enterImmersive();
   pushInsets();
   return Build.VERSION.SDK_INT>=30 ? WindowInsets.CONSUMED:insets;
  });
  if(Build.VERSION.SDK_INT<30){
   view.getViewTreeObserver().addOnGlobalLayoutListener(()->{
    Rect visible=new Rect();view.getWindowVisibleDisplayFrame(visible);
    int obscured=Math.max(0,view.getRootView().getHeight()-visible.bottom);
    boolean newKeyboard=obscured>120*getResources().getDisplayMetrics().density;
    // adjustResize normally shrinks the old WebView. Compensate only if it didn't.
    int extra=newKeyboard?Math.max(0,view.getHeight()-visible.height()):0;
    boolean closed=keyboard&&!newKeyboard;
    if(newKeyboard!=keyboard||extra!=keyboardBottom){
     keyboard=newKeyboard;keyboardBottom=extra;pushInsets();
    }
    if(closed)enterImmersive();
   });
  }
  enterImmersive();
  view.requestApplyInsets();
  view.loadUrl("https://"+HOST+"/index.html");
 }
 static WebResourceResponse error(int status,String name){return new WebResourceResponse("text/plain","UTF-8",status,name,Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);if(pending!=null && pending.length()<100000)b.putString("backup",pending);}
 public class Backup {
  @JavascriptInterface public void importJson(){runOnUiThread(()->picker(false));}
  @JavascriptInterface public void exportJson(String json){runOnUiThread(()->{
   if(json==null || json.getBytes(StandardCharsets.UTF_8).length>MAX){toast("O backup é grande demais.");return;} pending=json; picker(true);
  });}
 }
 void picker(boolean exporting) {
  Intent i=new Intent(exporting ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT);
  i.addCategory(Intent.CATEGORY_OPENABLE);
  i.setType(exporting?"application/json":"*/*");
  if(exporting)i.putExtra(Intent.EXTRA_TITLE,"meus-livros-backup.json");
  try{startActivityForResult(i,exporting?EXPORT:IMPORT);}catch(Exception e){toast("Não foi possível abrir o seletor de arquivos.");}
 }
 void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
 @Override protected void onActivityResult(int code,int result,Intent d) {
  super.onActivityResult(code,result,d);
  if(result!=RESULT_OK||d==null||d.getData()==null){if(code==EXPORT)pending=null;return;}
  Uri uri=d.getData(); String json=pending;
  if(code==EXPORT)pending=null;
  new Thread(()->{
   try {
    if(code==EXPORT){
     if(json==null) throw new IOException();
     try(OutputStream o=getContentResolver().openOutputStream(uri,"wt")){ if(o==null)throw new IOException();o.write(json.getBytes(StandardCharsets.UTF_8));}
     runOnUiThread(()->toast("Backup salvo."));
    } else if(code==IMPORT){
     try(InputStream i=getContentResolver().openInputStream(uri);ByteArrayOutputStream o=new ByteArrayOutputStream()){
      if(i==null)throw new IOException(); byte[] b=new byte[8192];int n;
      while((n=i.read(b))!=-1){if(o.size()+n>MAX)throw new IOException();o.write(b,0,n);}
      String s=new String(o.toByteArray(),StandardCharsets.UTF_8);
      runOnUiThread(()->view.evaluateJavascript("window.dispatchEvent(new CustomEvent('meus-livros:import',{detail:"+JSONObject.quote(s)+"}))",null));
     }
    }
   } catch(Exception e){runOnUiThread(()->toast("Não foi possível "+(code==EXPORT?"salvar":"importar")+" o backup."));}
  }).start();
 }
 static class URLConnectionMime {
  static String guess(String p){
   if(p.endsWith(".mjs")||p.endsWith(".js"))return "text/javascript";
   if(p.endsWith(".css"))return "text/css";
   if(p.endsWith(".svg"))return "image/svg+xml";
   if(p.endsWith(".webmanifest")||p.endsWith(".json"))return "application/json";
   String mime=java.net.URLConnection.guessContentTypeFromName(p);return mime==null?"application/octet-stream":mime;
  }
 }
}

