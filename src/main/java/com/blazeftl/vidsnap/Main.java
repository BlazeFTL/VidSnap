package com.blazeftl.vidsnap;

import android.app.*;
import android.content.*;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.net.http.SslCertificate;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import androidx.webkit.WebStorageCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import java.io.InputStream;
import java.io.ByteArrayInputStream;
import java.util.*;
import org.json.*;

public class Main extends Activity {
  static int P=0xff5e35b1,P2=P,BG=0xfff6f5fa,MENU=0xfff7f5fc,TONAL=0xffefe8fb;
  static final int INK=0xff1c1b22,SUB=0xff49454f,LINE=0xffcac4d0;
  static final String HOME="file:///android_asset/home.html";
  static final String WIDE="(()=>{let m=document.querySelector('meta[name=viewport]');if(!m){m=document.createElement('meta');m.name='viewport';(document.head||document.documentElement).appendChild(m)}m.content='width=1100'})()";
  static final String[][] ENGINES={{"Google","https://www.google.com/search?q=","google.com"},{"Bing","https://www.bing.com/search?q=","bing.com"},
    {"DuckDuckGo","https://duckduckgo.com/?q=","duckduckgo.com"},{"Perplexity","https://www.perplexity.ai/search?q=","perplexity.ai"},
    {"Wikipedia","https://en.wikipedia.org/wiki/Special:Search?search=","wikipedia.org"}};
  static class Tab{WebView w;volatile String url=HOME,ua;String mobileUa;boolean pinned,desktop,lazy;String title;Bitmap shot;final Media media=new Media();}
  Store history,marks;final List<String[]> closed=new ArrayList<>();
  final TabsPage tabsPage=new TabsPage(this);
  LinearLayout pick;ImageView shield,wipe,reload;ScrollView drop;LinearLayout dropList;
  final List<Tab> tabs=new ArrayList<>();
  final Handler h=new Handler(Looper.getMainLooper());
  Tab cur;WebView trap;FrameLayout host;EditText bar;TextView count,badge;FrameLayout dl;Wave prog;int found;final Pages pages=new Pages(this);AdBlock ads;SharedPreferences sp;boolean asking;Runnable resumed;final Filters filters=new Filters(this);final Updater updater=new Updater(this);final Engines engines=new Engines(this);final SettingsPage settings=new SettingsPage(this);
  Runnable picked;
  View custom;WebChromeClient.CustomViewCallback exit;
  static final int LIGHT=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
  final Set<Dialog> dialogs=Collections.newSetFromMap(new WeakHashMap<>());
  <T extends Dialog> T track(T d){dialogs.add(d);return d;}
  void closeDialogs(){for(Dialog d:new ArrayList<>(dialogs))if(d.isShowing())d.dismiss();}
  final String bridge="_s"+Long.toHexString(new Random().nextLong());
  String startJs="";

  protected void onCreate(Bundle state){
    super.onCreate(state);
    sp=getSharedPreferences("p",0);
    Accent.load(sp);
    ads=new AdBlock(getFilesDir(),getContentResolver());ads.enabled=sp.getBoolean("adblock",true);ads.update(false);
    Task.load(this);
    history=new Store(new java.io.File(getFilesDir(),"history.json"),300);
    marks=new Store(new java.io.File(getFilesDir(),"bookmarks.json"),1000);
    startJs=asset("inject.js").replace("__B__",bridge).replace("__S__",asset("scriptlets.js"));
    ServiceWorkerController.getInstance().setServiceWorkerClient(new ServiceWorkerClient(){
      public WebResourceResponse shouldInterceptRequest(WebResourceRequest r){
        Tab t=cur;
        return r.getUrl().toString().startsWith("http")?filter(r,t==null?HOME:t.url):null;
      }
    });
    try(InputStream in=getAssets().open("scan.js")){scanJs=new Scanner(in,"UTF-8").useDelimiter("\\A").next();}
    catch(java.io.IOException e){}
    ui();
    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);
    boolean keep=sp.getBoolean("restore",true);
    try{
      JSONArray pins=new JSONArray(sp.getString("pins","[]"));
      for(int i=0;i<pins.length();i++)newTab(pins.getString(i),true,false,true).pinned=true;
      JSONArray old=new JSONArray(keep?sp.getString("tabs","[]"):"[]");
      for(int i=0;i<old.length();i++){JSONArray e=old.getJSONArray(i);newTab(e.getString(0),true,false,true).title=e.getString(1);}
    }catch(JSONException e){}
    String link=state==null&&(getIntent().getFlags()&Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)==0?link(getIntent()):null;
    if(link!=null)newTab(link,true);
    else if(!keep||tabs.isEmpty())newTab(HOME,true);
    else{
      Tab last=tabs.get(tabs.size()-1);
      if(state!=null||!sp.getBoolean("startnew",false))select(tabs.get(Math.max(0,Math.min(sp.getInt("tab",0),tabs.size()-1))));
      else if(!last.pinned&&last.url.equals(HOME))select(last);
      else newTab(HOME,true);
    }
    if(!sp.getBoolean("setup",false))setup();
    for(Task t:Task.ALL)if(t.state==Task.QUEUED){Downloader.send(this,"pump");break;}
    if(getIntent().getBooleanExtra("downloads",false))pages.downloads();
  }
  String asset(String n){
    try(InputStream in=getAssets().open(n)){return new Scanner(in,"UTF-8").useDelimiter("\\A").next();}
    catch(java.io.IOException e){return "";}
  }
  WebResourceResponse filter(WebResourceRequest r,String top){
    String u=r.getUrl().toString();
    Map<String,String> q=r.getRequestHeaders();
    String origin=q.get("Origin"),from=origin;
    if(from==null||!from.startsWith("http")){
      from=q.get("Referer");
      if(from==null||from.endsWith(".css"))from=top;
    }
    int type=AdBlock.type(u,q);
    String res=ads.check(u,from,type,r.getMethod());
    if(res==null)return null;
    Map<String,String> head=new HashMap<>();
    if(!res.isEmpty())try{
      String f=AdBlock.resource(res);
      InputStream in=getAssets().open("redirect/"+f);
      head.put("Access-Control-Allow-Origin",origin==null?"*":origin);
      if(origin!=null)head.put("Access-Control-Allow-Credentials","true");
      return new WebResourceResponse(AdBlock.mime(f),"utf-8",200,"OK",head,in);
    }catch(java.io.IOException e){}
    boolean frame=type==AdBlock.FRAME;
    return new WebResourceResponse(frame?"text/html":"text/plain","utf-8",frame?200:403,frame?"OK":"Blocked",head,new ByteArrayInputStream(new byte[0]));
  }
  void ui(){
    getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
    getWindow().getDecorView().setSystemUiVisibility(LIGHT);
    LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setFocusableInTouchMode(true);
    LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(12),dp(4),dp(4),0);
    bar=new EditText(this);bar.setSingleLine();bar.setHint("Search or enter address");bar.setSelectAllOnFocus(true);bar.setTextSize(15);
    bar.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
    bar.setImeOptions(EditorInfo.IME_ACTION_GO);
    bar.setBackground(null);bar.setPadding(dp(6),0,dp(4),0);
    LinearLayout field=new LinearLayout(this);field.setGravity(Gravity.CENTER_VERTICAL);field.setBackground(box(14));field.setPadding(dp(4),0,dp(2),0);field.setClipToPadding(false);
    pick=new LinearLayout(this);pick.setGravity(Gravity.CENTER_VERTICAL);pick.setPadding(dp(7),0,dp(3),0);
    pick.setBackground(ripple(fill(TONAL,16)));
    pick.addView(logo(engine()),dp(20),dp(20));pick.addView(img(R.drawable.ic_expand,SUB),dp(18),dp(18));
    pick.setContentDescription("Search engine");pick.setOnClickListener(v->engineMenu(pick));
    pick.setVisibility(View.GONE);
    field.addView(pick,-2,dp(32));
    shield=ibtn(R.drawable.ic_search,SUB,()->{
      if(cur.url.startsWith("http"))siteInfo();
      else{bar.requestFocus();getSystemService(InputMethodManager.class).showSoftInput(bar,0);}
    });
    shield.setPadding(dp(9),dp(9),dp(9),dp(9));
    field.addView(shield,dp(40),dp(40));
    field.addView(bar,new LinearLayout.LayoutParams(0,-1,1));
    wipe=ibtn(R.drawable.ic_close,SUB,()->bar.setText(""));wipe.setContentDescription("Clear");
    reload=ibtn(R.drawable.ic_reload,SUB,()->cur.w.reload());reload.setContentDescription("Refresh");
    for(ImageView b:new ImageView[]{wipe,reload}){b.setPadding(dp(9),dp(9),dp(9),dp(9));b.setVisibility(View.GONE);field.addView(b,dp(40),dp(40));}
    bar.setOnEditorActionListener((v,x,e)->{go(v.getText().toString());return true;});
    top.addView(field,new LinearLayout.LayoutParams(0,dp(40),1));
    ImageView plus=ibtn(R.drawable.ic_add,INK,()->newTab(HOME));plus.setContentDescription("New tab");top.addView(plus);
    count=text("1",12);count.setGravity(Gravity.CENTER);count.setTypeface(null,1);
    GradientDrawable sq=fill(0,6);sq.setStroke(dp(2),INK);count.setBackground(new InsetDrawable(sq,dp(12),dp(8),dp(12),dp(8)));
    count.setOnClickListener(v->tabPage());top.addView(count,dp(48),dp(40));
    top.addView(ibtn(R.drawable.ic_more,INK,this::menu));
    for(int i=0;i<top.getChildCount();i++){
      View v=top.getChildAt(i);
      if(v instanceof ImageView){v.setPadding(dp(12),dp(8),dp(12),dp(8));v.getLayoutParams().height=dp(40);}
    }
    prog=new Wave(this);
    FrameLayout mid=new FrameLayout(this);host=new FrameLayout(this);mid.addView(host,-1,-1);
    dl=new FrameLayout(this);dl.setClipChildren(false);mid.setClipChildren(false);dl.setVisibility(View.GONE);
    ImageView fab=img(R.drawable.ic_download,Color.WHITE);fab.setPadding(dp(18),dp(18),dp(18),dp(18));
    fab.setBackground(ripple(accent(20)));fab.setElevation(dp(6));fab.setContentDescription("Download");fab.setOnClickListener(v->videos());drag(fab);
    dl.addView(fab,new FrameLayout.LayoutParams(dp(64),dp(64),Gravity.BOTTOM|Gravity.START));
    badge=text("",12);badge.setTextColor(Color.WHITE);badge.setTypeface(null,1);badge.setGravity(Gravity.CENTER);
    badge.setMinWidth(dp(24));badge.setPadding(dp(5),0,dp(5),0);badge.setBackground(fill(0xffb3261e,12));badge.setElevation(dp(8));
    dl.addView(badge,new FrameLayout.LayoutParams(-2,dp(24),Gravity.TOP|Gravity.END));
    FrameLayout.LayoutParams f=new FrameLayout.LayoutParams(dp(72),dp(72),Gravity.BOTTOM|Gravity.END);
    f.setMargins(0,0,dp(12),dp(20));mid.addView(dl,f);
    dropList=column();dropList.setPadding(dp(12),dp(4),dp(12),dp(24));
    drop=new ScrollView(this);drop.setBackgroundColor(BG);drop.addView(dropList);drop.setVisibility(View.GONE);
    mid.addView(drop,-1,-1);
    bar.setOnFocusChangeListener((v,on)->{
      drop.setVisibility(on?View.VISIBLE:View.GONE);
      if(on)suggest();else if(cur!=null)showUrl(cur);
      barState();
    });
    bar.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int a,int b,int c){}
      public void onTextChanged(CharSequence s,int a,int b,int c){barState();suggest();}
      public void afterTextChanged(Editable e){}
    });
    SwipeBar head=new SwipeBar(this);head.addView(top);head.addView(prog,-1,dp(10));
    root.addView(head);root.addView(status(false,null));root.addView(mid,new LinearLayout.LayoutParams(-1,0,1));
    setContentView(root);
  }
  void drag(View fab){
    int slop=ViewConfiguration.get(this).getScaledTouchSlop();
    fab.setOnTouchListener(new View.OnTouchListener(){
      float x,y,tx,ty;boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        switch(e.getActionMasked()){
          case MotionEvent.ACTION_DOWN:
            x=e.getRawX();y=e.getRawY();tx=dl.getTranslationX();ty=dl.getTranslationY();moved=false;v.setPressed(true);break;
          case MotionEvent.ACTION_MOVE:
            float dx=e.getRawX()-x,dy=e.getRawY()-y;
            if(!moved&&Math.hypot(dx,dy)<slop)break;
            moved=true;v.setPressed(false);
            View area=(View)dl.getParent();
            dl.setTranslationX(Math.max(-dl.getLeft(),Math.min(area.getWidth()-dl.getRight(),tx+dx)));
            dl.setTranslationY(Math.max(-dl.getTop(),Math.min(area.getHeight()-dl.getBottom(),ty+dy)));
            break;
          case MotionEvent.ACTION_UP:v.setPressed(false);if(!moved)v.performClick();break;
          case MotionEvent.ACTION_CANCEL:v.setPressed(false);break;
        }
        return true;
      }
    });
  }
  void undrag(){dl.setTranslationX(0);dl.setTranslationY(0);}
  void retheme(){
    Accent.load(sp);host.removeAllViews();ui();select(cur);found=0;
    for(Tab t:tabs)if(t.url.equals(HOME))t.w.reload();
  }
  protected void onNewIntent(Intent i){super.onNewIntent(i);if(updater.status(i))return;if(i.getBooleanExtra("downloads",false))pages.downloads();String u=link(i);if(u!=null){if(sp.getBoolean("setup",false))closeDialogs();blur();newTab(u);}}
  static String link(Intent i){
    String u=i.getDataString();
    return Intent.ACTION_VIEW.equals(i.getAction())&&u!=null&&u.matches("(?i)https?://.*")?u:null;
  }
  void adblock(boolean on){ads.enabled=on;sp.edit().putBoolean("adblock",on).apply();cur.w.reload();}

  String scanJs="";

  final Runnable tick=new Runnable(){public void run(){
    if(!detect()){dl.setVisibility(View.GONE);found=0;h.postDelayed(this,1000);return;}
    Tab t=cur;String ua=t.w.getSettings().getUserAgentString();
    t.media.tube(t.url);
    if(t.media.error!=null){toast(t.media.error);t.media.error=null;}
    if(t.media.yt==null)t.w.evaluateJavascript(scanJs,r->{
      try{
        JSONArray a=new JSONArray(r);
        for(int i=0;i<a.length();i++){
          JSONArray e=a.getJSONArray(i);
          if(e.getString(0).equals("v"))t.media.probe(e.getString(1),t.url,ua);
          else if(e.getString(0).equals("p"))t.media.poster=e.getString(1);
          else t.media.sub(e.getString(1),e.getString(2),t.url,ua);
        }
      }catch(JSONException x){}
    });
    int n=t.media.resolutions();
    if(t.media.items.isEmpty()&&!Ytdl.social(t.url))dl.setVisibility(View.GONE);
    else if(dl.getVisibility()!=View.VISIBLE){
      dl.setVisibility(View.VISIBLE);dl.setScaleX(0);dl.setScaleY(0);
      dl.animate().scaleX(1).scaleY(1).setDuration(350).setInterpolator(new OvershootInterpolator(2));
    }
    badge.setVisibility(n>0?View.VISIBLE:View.GONE);badge.setText(""+n);
    if(n>found){
      badge.setScaleX(1.6f);badge.setScaleY(1.6f);
      badge.animate().scaleX(1).scaleY(1).setDuration(300).setInterpolator(new OvershootInterpolator(3));
    }
    found=n;
    h.postDelayed(this,1000);
  }};
  protected void onResume(){super.onResume();h.post(tick);if(resumed!=null)resumed.run();updater.auto();engines.auto();}
  protected void onPause(){super.onPause();h.removeCallbacks(tick);Preview.pause();savePins();}

  Tab newTab(String url){return newTab(url,false);}
  Tab newTab(String url,boolean end){return newTab(url,end,true);}
  Tab newTab(String url,boolean end,boolean front){return newTab(url,end,front,false);}
  Tab newTab(String url,boolean end,boolean front,boolean lazy){
    Tab t=new Tab();t.lazy=lazy;
    WebView w=t.w=new WebView(this);
    WebSettings s=w.getSettings();
    s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
    s.setSupportMultipleWindows(true);s.setJavaScriptCanOpenWindowsAutomatically(true);
    s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
    s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);
    String ua=s.getUserAgentString().replace("; wv","");
    s.setUserAgentString(ua);
    t.ua=t.mobileUa=ua;
    CookieManager.getInstance().setAcceptThirdPartyCookies(w,true);
    w.addJavascriptInterface(new Object(){
      @JavascriptInterface public String page(String host,String up){return ads.page(host,up);}
      @JavascriptInterface public boolean blocked(String url,String page,String tag){return ads.blocked(url,page,tag);}
      @JavascriptInterface public String generic(String host,String tokens){return ads.generic(host,tokens);}
      @JavascriptInterface public void video(int vw,int vh){h.post(()->{if(custom!=null&&t==cur)setRequestedOrientation(vh>vw?ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT:ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);});}
    },bridge);
    boolean early=WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT);
    if(early)WebViewCompat.addDocumentStartJavaScript(w,startJs,Collections.singleton("*"));
    w.setOnLongClickListener(v->held(w));
    w.setDownloadListener((u,agent,cd,mime,len)->{
      if(!u.startsWith("http")){toast("Can't download "+u.split(":")[0]+": files yet");return;}
      String name=fileName(u,cd,mime);
      int dot=name.lastIndexOf('.');
      String ext=dot>0?name.substring(dot+1):"bin";
      Media.Item i=new Media.Item(u,t.url,agent,len,false);i.name=ext.toUpperCase();
      boolean blank=w.copyBackForwardList().getSize()==0;
      h.post(()->{
        if(blank&&tabs.size()>1)close(t);
        pages.sheet(Collections.singletonList(i),Collections.emptyList(),t.media,dot>0?name.substring(0,dot):name,ext);
      });
    });
    w.setWebViewClient(new WebViewClient(){
      public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
        String u=r.getUrl().toString();
        if(!r.isForMainFrame()&&u.startsWith("http")){
          WebResourceResponse no=filter(r,t.url);
          if(no!=null)return no;
          if(!detect())return null;
          String ref=r.getRequestHeaders().get("Referer");
          if(ref==null)ref=t.url;
          if(Media.looks(Media.full(u)))t.media.probe(u,ref,t.ua);
          else if(Subs.looks(u))t.media.sub(u,"",ref,t.ua);
        }
        return null;
      }
      public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
        String u=r.getUrl().toString();
        if(t.url.equals(HOME)&&u.startsWith("https://duckduckgo.com/?q=")&&engine()!=2){v.loadUrl(ENGINES[engine()][1]+u.substring(26));return true;}
        if(u.matches("(?is)(file|data|blob|about|javascript):.*"))return false;
        if(!u.startsWith("http")){popup(u);return true;}
        if(!r.isForMainFrame()||has("allow",AdBlock.site(u)))return false;
        if(popups()&&blocked(u)||ads.blocks(u,t.url)){toast("Blocked: "+AdBlock.host(u));return true;}
        if(!popups()||r.isRedirect()||r.hasGesture()||t.url.startsWith("file:")||AdBlock.site(u).equals(AdBlock.site(t.url)))return false;
        popup(u);return true;
      }
      public void onPageStarted(WebView v,String u,android.graphics.Bitmap icon){if(t==cur)undrag();t.url=u;t.media.clear();showUrl(t);if(!early)v.evaluateJavascript(startJs,null);}
      public void onPageCommitVisible(WebView v,String u){if(t.desktop&&u.startsWith("http"))v.evaluateJavascript(WIDE,null);if(u.equals(HOME))v.evaluateJavascript(Accent.home(),null);}
      public void onPageFinished(WebView v,String u){
        if(t.desktop&&u.startsWith("http"))v.evaluateJavascript(WIDE,null);
        if(u.equals(HOME))v.evaluateJavascript(Accent.home(),null);
        history.title(u,v.getTitle());
      }
      public void doUpdateVisitedHistory(WebView v,String u,boolean again){
        t.url=u;showUrl(t);
        if(!again&&u.startsWith("http"))history.add(u,null);
      }
    });
    w.setWebChromeClient(new WebChromeClient(){
      public void onShowCustomView(View v,CustomViewCallback c){enterFull(v,c);}
      public void onHideCustomView(){exitFull();}
      public void onReceivedTitle(WebView v,String title){history.title(v.getUrl(),title);}
      public void onProgressChanged(WebView v,int p){
        if(t!=cur)return;
        prog.set(p/100f,p<100);prog.setVisibility(p<100?View.VISIBLE:View.INVISIBLE);
      }
      public boolean onCreateWindow(WebView v,boolean dialog,boolean gesture,Message m){
        if(trap!=null)trap.destroy();
        trap=new WebView(Main.this);
        trap.setWebViewClient(new WebViewClient(){
          public boolean shouldOverrideUrlLoading(WebView x,WebResourceRequest r){popup(r.getUrl().toString());return true;}
        });
        ((WebView.WebViewTransport)m.obj).setWebView(trap);
        m.sendToTarget();
        return true;
      }
    });
    tabs.add(end?tabs.size():Math.max(tabs.indexOf(cur)+1,pins()),t);
    if(front)select(t);
    else{w.layout(0,0,host.getWidth(),host.getHeight());t.url=url;count.setText(""+tabs.size());}
    if(!lazy)w.loadUrl(url);
    return t;
  }

  static String fileName(String u,String cd,String mime){
    if(cd!=null){
      java.util.regex.Matcher x=java.util.regex.Pattern.compile("(?i)filename\\*\\s*=\\s*[^']*'[^']*'([^;]+)").matcher(cd);
      if(x.find())return Uri.decode(x.group(1).trim());
      x=java.util.regex.Pattern.compile("(?i)filename\\s*=\\s*(\"([^\"]*)\"|[^;]+)").matcher(cd);
      if(x.find())return (x.group(2)!=null?x.group(2):x.group(1)).trim();
    }
    String last=Uri.parse(u).getLastPathSegment();
    if(last!=null&&last.matches("(?i).+\\.(?!php|aspx?|jsp|cgi|html?)[a-z0-9]{1,5}"))return last;
    return URLUtil.guessFileName(u,cd,mime);
  }

  boolean held(WebView w){
    WebView.HitTestResult hit=w.getHitTestResult();
    int type=hit.getType();
    String href=type==WebView.HitTestResult.SRC_ANCHOR_TYPE?hit.getExtra():null;
    if(href==null&&type!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)return false;
    w.requestFocusNodeHref(new Handler(Looper.getMainLooper(),msg->{
      String u=msg.getData().getString("url");
      if(u==null||u.isEmpty())u=href;
      if(u!=null&&!isFinishing())linkMenu(u,msg.getData().getString("title"));
      return true;
    }).obtainMessage());
    return true;
  }
  void linkMenu(String u,String label){
    Dialog d=track(new Dialog(this));d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout p=column();p.setPadding(0,dp(12),0,dp(12));
    TextView head=text(u,18);head.setTypeface(null,1);head.setMaxLines(3);head.setEllipsize(TextUtils.TruncateAt.END);
    head.setPadding(dp(24),dp(12),dp(24),dp(16));p.addView(head);
    if(u.startsWith("http"))option(p,d,"Open link in new tab",()->{newTab(u,false,false);toast("Opened in new tab");});
    option(p,d,"Copy link",()->clip(u));
    String words=label==null?"":label.trim();
    if(!words.isEmpty())option(p,d,"Copy link text",()->clip(words));
    option(p,d,"Share link",()->share(u));
    ScrollView s=new ScrollView(this);s.addView(p);s.setBackground(fill(MENU,28));s.setClipToOutline(true);
    d.setContentView(s);
    d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    d.show();
    d.getWindow().setLayout(Math.min(getResources().getDisplayMetrics().widthPixels-dp(48),dp(420)),-2);
  }
  void option(LinearLayout p,Dialog d,String label,Runnable click){
    TextView t=text(label,16);t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(24),0,dp(24),0);
    t.setBackground(ripple(fill(MENU,0)));t.setOnClickListener(v->{d.dismiss();click.run();});
    p.addView(t,-1,dp(52));
  }
  void share(String u){startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,u),"Share"));}
  void clip(String s){
    getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("url",s));
    toast("Copied");
  }
  void showUrl(Tab t){
    if(t!=cur)return;
    if(!bar.hasFocus())bar.setText(t.url.equals(HOME)?"":t.url);
    barState();
  }
  void barState(){
    boolean f=bar.hasFocus(),web=cur!=null&&cur.url.startsWith("http");
    pick.setVisibility(f?View.VISIBLE:View.GONE);
    shield.setVisibility(f?View.GONE:View.VISIBLE);
    shield.setImageDrawable(ic(web?R.drawable.ic_shield:R.drawable.ic_search,SUB));
    shield.setContentDescription(web?"Site information":"Search");
    wipe.setVisibility(f&&bar.length()>0?View.VISIBLE:View.GONE);
    reload.setVisibility(!f&&cur!=null&&!cur.url.equals(HOME)?View.VISIBLE:View.GONE);
  }
  void blur(){
    getSystemService(InputMethodManager.class).hideSoftInputFromWindow(bar.getWindowToken(),0);
    bar.clearFocus();
  }
  void suggest(){
    if(drop==null||cur==null||!bar.hasFocus())return;
    dropList.removeAllViews();
    LinearLayout a=new LinearLayout(this);
    a.addView(chip(R.drawable.ic_copy,"Copy",this::copy),pages.weight(dp(40),0));
    a.addView(chip(R.drawable.ic_paste,"Paste",this::paste),pages.weight(dp(40),8));
    dropList.addView(a);
    String typed=bar.getText().toString(),q=typed.equals(cur.url)?"":typed.trim().toLowerCase();
    LinearLayout g=group(dropList,"History");
    for(Store.Page x:history.list){
      if(!q.isEmpty()&&!(x.url+" "+x.title).toLowerCase().contains(q))continue;
      LinearLayout r=oneLine(row(g,R.drawable.ic_history,x.name(),x.url,()->go(x.url)));
      ImageView del=ibtn(R.drawable.ic_close,SUB,()->{history.remove(x.url);suggest();});
      del.setContentDescription("Remove from history");r.addView(del);
      if(g.getChildCount()==30)break;
    }
    if(g.getChildCount()==0)row(g,R.drawable.ic_history,"No history",null,()->{});
  }
  void copy(){
    String s=bar.getText().toString();
    if(!s.isEmpty())clip(s);
  }
  void paste(){
    ClipData c=getSystemService(ClipboardManager.class).getPrimaryClip();
    if(c==null||c.getItemCount()==0){toast("Clipboard is empty");return;}
    int a=Math.max(0,bar.getSelectionStart()),b=Math.max(0,bar.getSelectionEnd());
    bar.getText().replace(Math.min(a,b),Math.max(a,b),c.getItemAt(0).coerceToText(this).toString().trim());
  }
  static LinearLayout oneLine(LinearLayout r){
    LinearLayout c=(LinearLayout)r.getChildAt(1);
    for(int i=0;i<c.getChildCount();i++){TextView t=(TextView)c.getChildAt(i);t.setMaxLines(1);t.setEllipsize(TextUtils.TruncateAt.END);}
    return r;
  }
  String name(Tab t){
    if(t.url.equals(HOME))return "New tab";
    String n=t.w.getTitle();
    return n!=null&&!n.isEmpty()?n:t.title!=null?t.title:t.url;
  }
  void shot(Tab t){
    int w=t.w.getWidth(),h=t.w.getHeight();
    if(w<=0||h<=0)return;
    Bitmap b=Bitmap.createBitmap(dp(88),dp(72),Bitmap.Config.RGB_565);
    Canvas c=new Canvas(b);c.drawColor(Color.WHITE);
    float k=(float)b.getWidth()/w;c.scale(k,k);c.translate(-t.w.getScrollX(),-t.w.getScrollY());
    t.w.draw(c);
    t.shot=b;
  }
  int pins(){int n=0;for(Tab t:tabs)if(t.pinned)n++;return n;}
  void pin(Tab t,boolean on){
    if(t.pinned==on)return;
    tabs.remove(t);t.pinned=on;tabs.add(pins(),t);savePins();
  }
  void savePins(){
    JSONArray a=new JSONArray(),all=new JSONArray();
    for(Tab t:tabs)if(t.pinned)a.put(t.url);else all.put(new JSONArray().put(t.url).put(name(t)));
    sp.edit().putString("pins",a.toString()).putString("tabs",all.toString()).putInt("tab",tabs.indexOf(cur)).apply();
  }
  void select(Tab t){
    exitFull();
    if(cur!=null&&cur!=t&&tabs.contains(cur))shot(cur);
    cur=t;host.removeAllViews();host.addView(t.w,-1,-1);undrag();
    if(t.lazy){t.lazy=false;t.w.loadUrl(t.url);}
    bar.clearFocus();showUrl(t);count.setText(""+tabs.size());prog.setVisibility(View.INVISIBLE);
  }
  void close(Tab t){
    int i=tabs.indexOf(t);
    if(i<0)return;
    if(t.url.startsWith("http")){
      closed.add(0,new String[]{t.url,name(t)});
      if(closed.size()>30)closed.remove(30);
    }
    tabs.remove(t);host.removeView(t.w);t.w.destroy();
    if(tabs.isEmpty())newTab(HOME);else select(t==cur?tabs.get(Math.max(0,i-1)):cur);
    savePins();
  }
  void go(String q){
    q=q.trim();
    if(q.isEmpty())return;
    if(!q.matches("(?i)https?://.*"))q=q.contains(".")&&!q.contains(" ")?"https://"+q:ENGINES[engine()][1]+Uri.encode(q);
    blur();cur.w.loadUrl(q);
  }
  public void onBackPressed(){
    if(custom!=null)exitFull();else if(bar.hasFocus())blur();else if(cur.w.canGoBack())cur.w.goBack();else if(tabs.size()>1&&!cur.pinned)close(cur);else super.onBackPressed();
  }

  void enterFull(View v,WebChromeClient.CustomViewCallback c){
    if(custom!=null){c.onCustomViewHidden();return;}
    blur();custom=v;exit=c;v.setBackgroundColor(Color.BLACK);
    ((ViewGroup)getWindow().getDecorView()).addView(v,-1,-1);
    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
    immersive(true);
  }
  void exitFull(){
    if(custom==null)return;
    ((ViewGroup)getWindow().getDecorView()).removeView(custom);custom=null;
    setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    immersive(false);
    exit.onCustomViewHidden();exit=null;
  }
  void immersive(boolean on){
    Window w=getWindow();
    WindowManager.LayoutParams lp=w.getAttributes();
    lp.layoutInDisplayCutoutMode=on?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES:WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
    w.setAttributes(lp);
    if(on)w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);else w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    w.getDecorView().setSystemUiVisibility(!on?LIGHT:View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
      |View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  }
  public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus&&custom!=null)immersive(true);}

  boolean detect(){return sp.getBoolean("detect",true);}
  void detect(boolean on){
    sp.edit().putBoolean("detect",on).apply();
    if(on){cur.w.reload();return;}
    for(Tab t:tabs)t.media.clear();
    dl.setVisibility(View.GONE);found=0;
  }

  Set<String> get(String k){return new HashSet<>(sp.getStringSet(k,new HashSet<>()));}
  boolean has(String k,String v){return get(k).contains(v);}
  void save(String k,String v){Set<String> s=get(k);s.add(v);sp.edit().putStringSet(k,s).apply();}

  static String key(String u){String s=AdBlock.site(u);return s.isEmpty()?u.split(":")[0]:s;}
  boolean blocked(String u){return has("block",key(u));}
  boolean popups(){return sp.getBoolean("popups",true);}
  void popup(String u){
    if(u.matches("(?is)(data|blob|about|javascript):.*"))return;
    String key=key(u);
    if(popups()&&blocked(u))return;
    boolean app=!u.matches("(?is)(https?|about|data|blob|javascript|file):.*");
    if(!app&&(has("allow",key)||u.startsWith("http")&&AdBlock.site(u).equals(AdBlock.site(cur.url)))){open(u);return;}
    if(ads.blocks(u,cur.url)){toast("Blocked popup: "+key);return;}
    if(app){appLink(u);return;}
    if(!popups()){if(u.startsWith("http"))open(u);return;}
    if(asking||isFinishing())return;
    asking=true;
    Dialog d=track(new Dialog(this));LinearLayout p=panel("Popup blocked");
    p.addView(text(u.length()>90?u.substring(0,90)+"…":u,13));
    LinearLayout g=group(p,null);
    row(g,R.drawable.ic_block,"Always block "+key,null,()->{d.dismiss();save("block",key);});
    row(g,R.drawable.ic_close,"Block",null,d::dismiss);
    row(g,R.drawable.ic_check,"Allow once",null,()->{d.dismiss();open(u);});
    row(g,R.drawable.ic_shield,"Always allow "+key,null,()->{d.dismiss();save("allow",key);open(u);});
    d.setOnDismissListener(x->asking=false);
    show(d,p);
  }
  void appLink(String u){
    Intent i;
    try{i=Intent.parseUri(u,Intent.URI_INTENT_SCHEME);}catch(Exception e){return;}
    i.addCategory(Intent.CATEGORY_BROWSABLE);i.setComponent(null);i.setSelector(null);
    String pkg=i.getPackage(),scheme=i.getScheme();
    String id=pkg!=null?pkg:scheme==null?key(u):scheme.startsWith("http")?AdBlock.site(i.getDataString()):scheme;
    if(has("stay",id)||asking||isFinishing())return;
    asking=true;
    String found=appName(i,pkg),app=found==null?"another app":found;
    Dialog d=track(new Dialog(this));LinearLayout p=panel("Open "+app+"?");
    p.addView(text("This page wants to leave VidSnap and open "+app+".",14));
    LinearLayout g=group(p,null);
    row(g,R.drawable.ic_forward,"Open app",null,()->{d.dismiss();open(u);});
    row(g,R.drawable.ic_close,"Stay here",null,d::dismiss);
    row(g,R.drawable.ic_block,"Never ask again","Always stay here for this app",()->{d.dismiss();save("stay",id);});
    d.setOnDismissListener(x->asking=false);
    show(d,p);
  }
  String appName(Intent i,String pkg){
    PackageManager pm=getPackageManager();
    try{
      if(pkg==null){
        android.content.pm.ResolveInfo r=pm.resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);
        if(r!=null&&!"android".equals(r.activityInfo.packageName))pkg=r.activityInfo.packageName;
      }
      if(pkg!=null)return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();
    }catch(PackageManager.NameNotFoundException e){}
    String host=i.getData()==null?null:i.getData().getHost();
    if(host==null||!host.contains("."))return null;
    String s=AdBlock.site("https://"+host);
    int dot=s.indexOf('.');
    return dot<1?null:Character.toUpperCase(s.charAt(0))+s.substring(1,dot);
  }
  void open(String u){
    if(u.startsWith("http")){newTab(u);return;}
    try{
      Intent i=Intent.parseUri(u,Intent.URI_INTENT_SCHEME);
      i.addCategory(Intent.CATEGORY_BROWSABLE);i.setComponent(null);i.setSelector(null);
      startActivity(i);
    }catch(Exception e){toast("No app for this link");}
  }

  int engine(){return sp.getInt("engine",2);}
  ImageView logo(int i){
    ImageView v=img(R.drawable.ic_search,SUB);
    java.io.File f=new java.io.File(getFilesDir(),"engine"+i+".png");
    Bitmap saved=android.graphics.BitmapFactory.decodeFile(f.getPath());
    if(saved!=null){v.setImageBitmap(saved);return v;}
    new Thread(()->{
      try(InputStream in=new java.net.URL("https://www.google.com/s2/favicons?sz=128&domain="+ENGINES[i][2]).openStream()){
        Bitmap b=android.graphics.BitmapFactory.decodeStream(in);
        if(b==null)return;
        java.io.File tmp=java.io.File.createTempFile("engine",null,getFilesDir());
        try(java.io.OutputStream o=new java.io.FileOutputStream(tmp)){b.compress(Bitmap.CompressFormat.PNG,100,o);}
        tmp.renameTo(f);
        h.post(()->v.setImageBitmap(b));
      }catch(java.io.IOException e){}
    }).start();
    return v;
  }
  void engineMenu(ViewGroup chip){
    Dialog d=track(new Dialog(this));d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout p=column();
    TextView head=text("Search with",13);head.setTextColor(SUB);head.setPadding(dp(16),dp(12),dp(16),dp(8));p.addView(head);
    for(int i=0;i<ENGINES.length;i++){
      int n=i;
      LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(16),0,dp(12),0);
      r.addView(logo(i),dp(22),dp(22));
      TextView t=text(ENGINES[i][0],16);t.setPadding(dp(18),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
      if(i==engine())r.addView(img(R.drawable.ic_check,P),dp(20),dp(20));
      r.setBackground(ripple(fill(i==engine()?TONAL:MENU,0)));
      r.setOnClickListener(v->{
        d.dismiss();sp.edit().putInt("engine",n).apply();
        chip.removeViewAt(0);chip.addView(logo(n),0,new LinearLayout.LayoutParams(dp(20),dp(20)));
      });
      p.addView(r,-1,dp(48));
    }
    overlay(d,p,Gravity.TOP|Gravity.START,dp(52));
  }
  void tabPage(){blur();tabsPage.show();}
  void siteInfo(){
    WebView w=cur.w;String url=cur.url,host=Uri.parse(url).getHost();
    if(host==null)return;
    Dialog d=track(new Dialog(this));
    LinearLayout p=column();p.setPadding(dp(16),dp(16),dp(16),dp(24));
    LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);
    ImageView icon=img(R.drawable.ic_globe,P);
    Bitmap fav=w.getFavicon();if(fav!=null)icon.setImageBitmap(fav);
    icon.setBackground(fill(Color.WHITE,12));icon.setPadding(dp(9),dp(9),dp(9),dp(9));
    head.addView(icon,dp(44),dp(44));
    LinearLayout names=column();names.setPadding(dp(8),0,0,0);
    TextView title=text(name(cur),16),sub=text(host,13);
    title.setTypeface(null,1);sub.setTextColor(SUB);
    for(TextView t:new TextView[]{title,sub}){t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);names.addView(t);}
    head.addView(names,new LinearLayout.LayoutParams(0,-2,1));
    p.addView(head);
    LinearLayout g=group(p,null);((LinearLayout.LayoutParams)g.getLayoutParams()).topMargin=dp(12);
    boolean https=url.startsWith("https:");
    SslCertificate c=https?w.getCertificate():null;
    String by=c==null?null:c.getIssuedBy().getOName();
    row(g,https?R.drawable.ic_shield:R.drawable.ic_warning,https?"Secure connection":"Connection not secure",by==null||by.isEmpty()?null:"Verified by "+by,()->{});
    String site=AdBlock.site(url);
    boolean full=WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA);
    row(g,R.drawable.ic_delete,"Clear cookies and site data",(full?"Cookies, storage and cache for ":"Cookies and storage for ")+site,()->{
      d.dismiss();pages.confirm("Clear data for "+site+"?","You will be signed out of this site.",()->clearSite(w,url));
    });
    show(d,p);
  }
  void clearSite(WebView w,String url){
    if(WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA))try{
      WebStorageCompat.deleteBrowsingDataForSite(WebStorage.getInstance(),url,w::reload);
      return;
    }catch(IllegalArgumentException e){}
    Uri u=Uri.parse(url);
    CookieManager jar=CookieManager.getInstance();
    String all=jar.getCookie(url);
    if(all!=null)for(String pair:all.split(";")){
      String dead=pair.split("=",2)[0].trim()+"=; Max-Age=0; Path=/"+(url.startsWith("https:")?"; Secure":"");
      jar.setCookie(url,dead);
      for(String d=u.getHost();d.contains(".");d=d.substring(d.indexOf('.')+1))jar.setCookie(url,dead+"; Domain="+d);
    }
    jar.flush();
    WebStorage.getInstance().deleteOrigin(u.getScheme()+"://"+u.getAuthority());
    w.evaluateJavascript("localStorage.clear();sessionStorage.clear();indexedDB.databases().then(a=>a.forEach(d=>indexedDB.deleteDatabase(d.name)));caches.keys().then(a=>a.forEach(k=>caches.delete(k)))",null);
    h.postDelayed(w::reload,600);
  }
  void menu(){
    blur();
    Dialog d=track(new Dialog(this));d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    LinearLayout p=column();
    LinearLayout nav=new LinearLayout(this);
    boolean web=cur.url.startsWith("http");
    int[] ic={R.drawable.ic_back,R.drawable.ic_forward,R.drawable.ic_share,R.drawable.ic_reload};
    String[] names={"Back","Forward","Share","Refresh"};
    boolean[] on={cur.w.canGoBack(),cur.w.canGoForward(),web,true};
    Runnable[] act={()->cur.w.goBack(),()->cur.w.goForward(),()->share(cur.url),()->cur.w.reload()};
    for(int i=0;i<4;i++){
      Runnable r=act[i];
      ImageView b=ibtn(ic[i],on[i]?SUB:0xffb4b1bd,()->{d.dismiss();r.run();});
      b.setEnabled(on[i]);b.setContentDescription(names[i]);
      nav.addView(b,new LinearLayout.LayoutParams(0,dp(52),1));
    }
    p.addView(nav);line(p);
    item(p,d,R.drawable.ic_history,"History",()->pages.saved("History",history,R.drawable.ic_history));
    item(p,d,R.drawable.ic_star_fill,"Bookmarks",()->pages.saved("Bookmarks",marks,R.drawable.ic_star_fill));
    item(p,d,R.drawable.ic_download,"Downloads",pages::downloads);
    line(p);
    item(p,d,R.drawable.ic_add,"New tab",()->newTab(HOME));
    item(p,d,R.drawable.ic_tabs,"Tabs",this::tabPage);
    boolean saved=web&&marks.has(cur.url);
    item(p,d,saved?R.drawable.ic_star_fill:R.drawable.ic_star,saved?"Remove bookmark":"Bookmark page",()->{
      if(!web){toast("Open a site first");return;}
      if(saved){marks.remove(cur.url);toast("Bookmark removed");}
      else{marks.add(cur.url,cur.w.getTitle());toast("Bookmarked");}
    });
    LinearLayout desk=item(p,d,R.drawable.ic_desktop,"Desktop site",this::desktop);
    state(desk,cur.desktop);
    state(item(p,d,R.drawable.ic_block,"Ad blocker",()->adblock(!ads.enabled)),ads.enabled);
    state(item(p,d,R.drawable.ic_movie,"Media detection",()->detect(!detect())),detect());
    line(p);
    item(p,d,R.drawable.ic_filter,"Filter lists",filters::show);
    if(popups())item(p,d,R.drawable.ic_shield,"Popup rules",this::rules);
    item(p,d,R.drawable.ic_settings,"Settings",settings::show);
    overlay(d,p,Gravity.TOP|Gravity.END,dp(8));
  }
  void state(LinearLayout row,boolean on){
    TextView t=text(on?"On":"Off",13);t.setGravity(Gravity.CENTER);t.setTypeface(null,1);
    t.setTextColor(on?Color.WHITE:INK);t.setBackground(on?accent(16):fill(0xffebe9f1,16));
    row.addView(t,dp(48),dp(30));
  }
  void overlay(Dialog d,LinearLayout p,int gravity,int y){
    p.setPadding(0,dp(4),0,dp(4));
    ScrollView s=new ScrollView(this);s.addView(p);s.setBackground(fill(MENU,18));s.setClipToOutline(true);
    d.setContentView(s);
    Window w=d.getWindow();w.setBackgroundDrawableResource(android.R.color.transparent);w.setGravity(gravity);w.setDimAmount(.12f);
    WindowManager.LayoutParams lp=w.getAttributes();lp.x=dp(8);lp.y=y;w.setAttributes(lp);
    d.show();w.setLayout(dp(264),-2);
    s.setAlpha(0);s.animate().alpha(1).setDuration(140);
  }
  LinearLayout item(LinearLayout p,Dialog d,int icon,String label,Runnable click){return item(p,d::dismiss,icon,label,click);}
  LinearLayout item(LinearLayout p,Runnable close,int icon,String label,Runnable click){
    LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(16),0,dp(12),0);
    r.addView(img(icon,SUB),dp(22),dp(22));
    TextView t=text(label,16);t.setPadding(dp(18),0,0,0);r.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    r.setBackground(ripple(fill(MENU,0)));r.setOnClickListener(v->{close.run();click.run();});
    p.addView(r,-1,dp(48));return r;
  }
  void line(LinearLayout p){View v=new View(this);v.setBackgroundColor(0xffe0dee7);p.addView(v,-1,dp(1));}
  void desktop(){
    Tab t=cur;t.desktop=!t.desktop;
    t.ua=t.desktop?t.mobileUa.replaceFirst("\\([^)]*\\)","(X11; Linux x86_64)").replace("Version/4.0 ","").replace("Mobile ",""):t.mobileUa;
    t.w.getSettings().setUserAgentString(t.ua);
    t.w.reload();
  }
  void rules(){
    Dialog d=screen();LinearLayout p=page(d,"Popup rules");
    for(String k:new String[]{"block","allow","stay"}){
      boolean b=k.equals("block"),stay=k.equals("stay");
      LinearLayout g=group(p,b?"Blocked":stay?"Apps never asked about":"Allowed");
      for(String v:get(k)){
        String label=v;
        if(stay)try{label=getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(v,0)).toString();}catch(PackageManager.NameNotFoundException e){}
        row(g,b||stay?R.drawable.ic_block:R.drawable.ic_check,label,null,()->{}).addView(ibtn(R.drawable.ic_delete,SUB,()->{
          Set<String> s=get(k);s.remove(v);sp.edit().putStringSet(k,s).apply();d.dismiss();rules();
        }));
      }
      if(g.getChildCount()==0)row(g,R.drawable.ic_shield,"No rules yet",b?"Use Always block on a popup":stay?"Use Never ask again on an app prompt":"Use Always allow on a popup",()->{});
    }
  }
  View status(boolean keep,Runnable done){
    LinearLayout c=column();c.setPadding(dp(16),dp(4),dp(16),dp(4));c.setVisibility(keep?View.VISIBLE:View.GONE);
    TextView t=text("",13);t.setTextColor(SUB);c.addView(t);
    Wave w=new Wave(this);c.addView(w,-1,dp(12));
    Runnable r=new Runnable(){
      int seen=ads.gen;
      public void run(){
        boolean b=ads.busy();
        if(b){t.setText(ads.status());w.set(ads.fraction(),true);}
        else if(keep){t.setText(ads.summary());w.set(1,false);}
        c.setVisibility(b||keep?View.VISIBLE:View.GONE);
        h.postDelayed(this,250);
        if(seen!=ads.gen){seen=ads.gen;if(done!=null)done.run();}
      }
    };
    c.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
      public void onViewAttachedToWindow(View v){h.post(r);}
      public void onViewDetachedFromWindow(View v){h.removeCallbacks(r);}
    });
    if(keep)c.setOnClickListener(v->{if(!ads.busy()&&ads.missing()>0)ads.update(false);});
    return c;
  }
  void setup(){
    Dialog d=screen();LinearLayout p=page(d,"Set up VidSnap"),g=group(p,"Storage");
    resumed=()->{
      boolean ok=allFiles();g.removeAllViews();
      row(g,ok?R.drawable.ic_check:R.drawable.ic_download,"All files access",ok?"Allowed":"Tap to allow",this::askFiles);
    };
    resumed.run();
    d.setCancelable(false);
    ((ViewGroup)((ViewGroup)p.getParent().getParent()).getChildAt(0)).getChildAt(0).setVisibility(View.GONE);
    group(p,"Filter lists").addView(status(true,null));
    TextView skip=text("Continue without filters",13);
    skip.setTextColor(P);skip.setGravity(Gravity.END);skip.setPadding(dp(16),dp(12),dp(16),dp(4));skip.setOnClickListener(v->d.dismiss());
    TextView next=filled(p,R.drawable.ic_check,"Continue",()->{if(ads.db!=null)d.dismiss();else ads.update(false);});
    p.addView(skip,-1,-2);
    d.setOnDismissListener(x->{resumed=null;sp.edit().putBoolean("setup",true).apply();if(!isFinishing()&&!Packs.ready(this))pages.engine(true,null);});
    new Runnable(){public void run(){
      if(!d.isShowing())return;
      boolean busy=ads.busy(),ready=ads.db!=null;
      next.setEnabled(!busy);next.setAlpha(busy?.4f:1f);
      next.setText(busy?"Updating filters…":ready?"Continue":"Retry");
      skip.setVisibility(!busy&&!ready?View.VISIBLE:View.GONE);
      h.postDelayed(this,250);
    }}.run();
  }
  boolean allFiles(){
    return Build.VERSION.SDK_INT>=30?Environment.isExternalStorageManager()
      :checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE")==PackageManager.PERMISSION_GRANTED;
  }
  void askFiles(){
    if(allFiles())return;
    if(Build.VERSION.SDK_INT<30){requestPermissions(new String[]{"android.permission.WRITE_EXTERNAL_STORAGE","android.permission.READ_EXTERNAL_STORAGE"},2);return;}
    try{startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())));}
    catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));}
  }
  public void onRequestPermissionsResult(int code,String[] names,int[] results){
    if(resumed==null)return;
    if(code==1)askFiles();
    resumed.run();
  }
  void pickDir(Runnable done){
    picked=done;
    try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),9);}
    catch(ActivityNotFoundException e){toast("No folder picker found");}
  }
  protected void onActivityResult(int code,int result,Intent data){
    if(code==9&&result==RESULT_OK&&data!=null&&data.getData()!=null){
      Uri u=data.getData();
      getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
      sp.edit().putString("dir",u.toString()).apply();
      if(picked!=null)picked.run();
    }
    if(result==RESULT_OK&&data!=null&&(code==Filters.ADD||code==Filters.RELINK))filters.result(code,data);
  }
  void videos(){
    Ytdl.retry(cur.url);
    String title=cur.media.title!=null?cur.media.title:cur.w.getTitle();
    if(title==null||title.trim().isEmpty())title="video_"+System.currentTimeMillis()/1000;
    pages.sheet(cur.media.videos(),cur.media.subtitles(),cur.media,title,null);
  }

  int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
  GradientDrawable fill(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;}
  GradientDrawable accent(int r){GradientDrawable g=fill(P,r);g.setOrientation(GradientDrawable.Orientation.TL_BR);g.setColors(new int[]{P,P2});return g;}
  GradientDrawable box(int r){GradientDrawable g=fill(Color.WHITE,r);g.setStroke(dp(1)+1,LINE);return g;}
  TextView text(String s,int size){
    TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(INK);t.setPadding(dp(4),dp(4),dp(4),dp(4));
    return t;
  }
  Drawable ic(int res,int color){Drawable x=getDrawable(res).mutate();x.setTint(color);return x;}
  void lead(TextView t,int res,int color){t.setCompoundDrawablesRelativeWithIntrinsicBounds(ic(res,color),null,null,null);t.setCompoundDrawablePadding(dp(12));}
  ImageView img(int res,int color){ImageView v=new ImageView(this);v.setImageDrawable(ic(res,color));return v;}
  ImageView ibtn(int res,int color,Runnable click){
    ImageView v=img(res,color);v.setPadding(dp(12),dp(12),dp(12),dp(12));v.setOnClickListener(x->click.run());
    v.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));return v;
  }
  LinearLayout chip(int icon,String label,Runnable click){
    LinearLayout c=new LinearLayout(this);c.setGravity(Gravity.CENTER);c.setPadding(dp(14),0,dp(14),0);
    c.setBackground(ripple(fill(TONAL,20)));
    c.addView(img(icon,P),dp(18),dp(18));
    TextView t=text(label,14);t.setTextColor(P);t.setTypeface(null,1);t.setPadding(dp(8),0,0,0);c.addView(t);
    c.setOnClickListener(v->click.run());return c;
  }
  LinearLayout column(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);return p;}
  LinearLayout panel(String title){
    LinearLayout p=column();p.setPadding(dp(16),dp(16),dp(16),dp(24));p.addView(text(title,22));return p;
  }
  Dialog screen(){return track(new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar));}
  LinearLayout page(Dialog d,String title){return page(d,title,null);}
  LinearLayout page(Dialog d,String title,View action){
    LinearLayout root=column();root.setBackgroundColor(BG);
    LinearLayout head=new LinearLayout(this);head.setGravity(Gravity.CENTER_VERTICAL);head.setPadding(dp(4),dp(8),dp(action==null?16:4),dp(8));
    head.addView(ibtn(R.drawable.ic_back,INK,d::dismiss));
    TextView t=text(title,22);t.setPadding(dp(12),0,0,0);head.addView(t,new LinearLayout.LayoutParams(0,-2,1));
    if(action!=null)head.addView(action,dp(48),dp(48));
    root.addView(head);
    LinearLayout p=column();p.setPadding(dp(16),0,dp(16),dp(24));
    ScrollView s=new ScrollView(this);s.addView(p);root.addView(s,-1,-1);
    d.setContentView(root);
    chrome(d);
    d.show();return p;
  }
  void chrome(Dialog d){
    Window w=d.getWindow();w.setStatusBarColor(BG);w.setNavigationBarColor(BG);
    w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  }
  LinearLayout group(LinearLayout p,String header){
    if(header!=null){TextView t=text(header,14);t.setTextColor(P);t.setTypeface(null,1);t.setPadding(dp(12),dp(20),0,dp(8));p.addView(t);}
    LinearLayout g=column();p.addView(g,-1,-2);return g;
  }
  RippleDrawable ripple(Drawable x){return new RippleDrawable(ColorStateList.valueOf(TONAL),x,null);}
  Drawable card(int top,int bottom){
    GradientDrawable x=fill(Color.WHITE,0);float a=dp(top),b=dp(bottom);
    x.setCornerRadii(new float[]{a,a,a,a,b,b,b,b});return ripple(x);
  }
  LinearLayout row(LinearLayout g,int icon,String title,String sub,Runnable click){
    LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(dp(64));
    int n=g.getChildCount();
    if(n>0)g.getChildAt(n-1).setBackground(card(n==1?22:4,4));
    r.setBackground(card(n==0?22:4,22));r.setPadding(dp(16),dp(8),dp(8),dp(8));
    r.addView(img(icon,P),dp(24),dp(24));
    LinearLayout c=column();c.setPadding(dp(12),0,dp(8),0);
    TextView a=text(title,16);a.setMaxLines(2);c.addView(a);
    if(sub!=null){TextView b=text(sub,13);b.setTextColor(SUB);b.setMaxLines(4);c.addView(b);}
    r.addView(c,new LinearLayout.LayoutParams(0,-2,1));
    r.setOnClickListener(v->click.run());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(2);
    g.addView(r,lp);return r;
  }
  TextView filled(LinearLayout p,int icon,String label,Runnable click){
    TextView t=text(label,15);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(18),0,dp(22),0);
    lead(t,icon,Color.WHITE);t.setBackground(ripple(accent(24)));t.setOnClickListener(v->click.run());
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48));lp.gravity=Gravity.END;lp.topMargin=dp(12);p.addView(t,lp);return t;
  }
  void show(Dialog d,LinearLayout p){
    d.requestWindowFeature(Window.FEATURE_NO_TITLE);
    ScrollView s=new ScrollView(this);s.addView(p);s.setBackground(fill(BG,28));
    d.setContentView(s);d.show();
    Window w=d.getWindow();
    w.setBackgroundDrawableResource(android.R.color.transparent);w.setLayout(-1,-2);w.setGravity(Gravity.BOTTOM);
  }
  void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
