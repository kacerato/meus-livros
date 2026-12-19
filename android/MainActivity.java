package br.com.meuslivros.app;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.webkit.*;
import android.net.Uri;
import android.graphics.Color;
import android.view.View;
import android.view.WindowInsets;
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
 boolean local(Uri uri) { return "https".equals(uri.getScheme()) && HOST.equals(uri.getHost()) && uri.getPort()==-1 && uri.getUserInfo()==null; }
 boolean remote(Uri uri) {
  return "https".equals(uri.getScheme()) && uri.getPort()==-1 && uri.getUserInfo()==null &&
       ("covers.openlibrary.org".equals(uri.getHost()) || "openlibrary.org".equals(uri.getHost()));
 }
 @Override public void onCreate(Bundle state) {
  super.onCreate(state);
  if(state!=null) pending=state.getString("backup");
  getWindow().setStatusBarColor(Color.rgb(221,244,255)); getWindow().setNavigationBarColor(Color.rgb(221,244,255));
  view=new WebView(this); view.setBackgroundColor(Color.rgb(221,244,255));
  WebSettings settings=view.getSettings();
  settings.setJavaScriptEnabled(true); settings.setDomStorageEnabled(true);
  settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
  view.getSettings().setUserAgentString(settings.getUserAgentString()+" MeusLivrosAndroid/1");
  settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
  view.addJavascriptInterface(new Backup(), "AndroidBackup");
  view.setWebViewClient(new WebViewClient(){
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
  view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
      | (Build.VERSION.SDK_INT>=26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
  setContentView(view);
  if(Build.VERSION.SDK_INT>=35) {
   view.setOnApplyWindowInsetsListener((v,insets)->{
    android.graphics.Insets bounds=insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
    v.setPadding(bounds.left,bounds.top,bounds.right,bounds.bottom);
    return insets;
   });
   view.requestApplyInsets();
  }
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

