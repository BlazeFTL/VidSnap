package com.blazeftl.vidsnap;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.*;
import android.widget.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

class SettingsPage{
  private static final String[] EVERY={"Weekly","15 days","Monthly"};
  private static final int[] RETRIES={0,1,3,5,10};
  private static final int OUTLINE=0xff85736e;
  private final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
  private final Main m;
  SettingsPage(Main m){this.m=m;}

  interface Build{void on(LinearLayout p,Runnable again);}

  void show(){main(m.screen());}

  private void main(Dialog d){
    LinearLayout p=page(d,"Settings");
    LinearLayout find=new LinearLayout(m);find.setGravity(Gravity.CENTER_VERTICAL);find.setPadding(m.dp(18),0,m.dp(18),0);
    find.setBackground(m.fill(Accent.mix(.11f),28));
    find.addView(m.img(R.drawable.ic_search,Main.SUB),m.dp(22),m.dp(22));
    EditText q=new EditText(m);q.setHint("Search settings");q.setSingleLine();q.setBackground(null);q.setTextSize(16);q.setPadding(m.dp(14),0,0,0);
    find.addView(q,new LinearLayout.LayoutParams(0,-1,1));
    p.addView(find,-1,m.dp(56));
    LinearLayout body=m.column();p.addView(body,-1,-2);
    q.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int a,int b,int c){}
      public void onTextChanged(CharSequence s,int a,int b,int c){list(d,body,s.toString().trim().toLowerCase());}
      public void afterTextChanged(Editable e){}
    });
    list(d,body,"");
  }

  private void list(Dialog d,LinearLayout body,String q){
    body.removeAllViews();
    if(q.isEmpty()&&m.updater.available())updateCard(body);
    LinearLayout g=group(body,12);
    category(d,g,q,R.drawable.ic_sparkle,8,.09f,"Appearance",Accent.NAMES[Accent.index(m.sp)]+" theme","theme color colour",this::appearance);
    category(d,g,q,R.drawable.ic_download,4,.11f,"Downloads",m.sp.getInt("conn",8)+" connections · "+m.sp.getInt("retries",3)+" retries","folder location connections simultaneous retry",this::downloads);
    category(d,g,q,R.drawable.ic_tabs,12,.05f,"Tabs",m.sp.getBoolean("restore",true)?"Restored on startup":"Fresh on startup","restore startup new tab",this::tabs);
    category(d,g,q,R.drawable.ic_shield,6,.05f,"Privacy",m.ads.enabled?"Ad blocker on":"Ad blocker off","ad popup blocker clear history cookies cache data",this::privacy);
    category(d,g,q,R.drawable.ic_bolt,0,0,"Engines","yt-dlp · NewPipeExtractor","extractor youtube",this::engines);
    category(d,g,q,R.drawable.ic_bell,10,.07f,"Updates","v"+m.updater.current()+" · "+EVERY[every()],"check version weekly monthly",this::updates);
    category(d,g,q,R.drawable.ic_info,4,-.06f,"About","Features, credits & GitHub","github repo vidsnap version",this::about);
    if(g.getChildCount()==0)item(g,"No results",null,null);
  }

  private void category(Dialog parent,LinearLayout g,String q,int icon,int lobes,float depth,String title,String sub,String words,Build build){
    if(!(title+" "+sub+" "+words).toLowerCase().contains(q))return;
    LinearLayout r=item(g,title,sub,()->{
      Dialog d=m.screen();
      open(d,title,build,0);
      d.setOnDismissListener(x->{if(parent.isShowing())main(parent);});
    });
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(44),m.dp(44));lp.rightMargin=m.dp(14);
    r.addView(badge(icon,lobes,depth,Accent.mix(.42f),shade(.7f)),0,lp);
    ImageView arrow=m.img(R.drawable.ic_expand,Main.SUB);arrow.setRotation(-90);
    r.addView(arrow,m.dp(24),m.dp(24));
  }

  private void updateCard(LinearLayout body){
    LinearLayout c=m.column();c.setBackground(m.fill(Accent.mix(.24f),32));c.setPadding(m.dp(16),m.dp(16),m.dp(16),m.dp(16));
    LinearLayout head=new LinearLayout(m);head.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(badge(R.drawable.ic_download,10,.07f,shade(.45f),Color.WHITE),m.dp(52),m.dp(52));
    LinearLayout col=m.column();col.setPadding(m.dp(12),0,0,0);
    TextView a=m.text("Update available",20);a.setTypeface(medium);col.addView(a);
    long bytes=m.sp.getLong("upSize",0);
    String size=bytes>0?Media.mb(bytes):null;
    col.addView(m.pages.muted("VidSnap "+m.updater.latest()+" · you have "+m.updater.current()+(size==null?"":" · "+size),13));
    head.addView(col,new LinearLayout.LayoutParams(0,-2,1));
    c.addView(head);
    LinearLayout act=new LinearLayout(m);act.setPadding(0,m.dp(14),0,0);
    act.addView(m.pages.pill(size==null?"Update now":"Update now ("+size+")",true,m.updater::install),m.pages.weight(m.dp(48),0));
    TextView news=m.pages.pill("What's new",false,()->m.updater.prompt(true));news.setPadding(m.dp(18),0,m.dp(18),0);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,m.dp(48));lp.leftMargin=m.dp(8);
    act.addView(news,lp);
    c.addView(act);
    LinearLayout.LayoutParams out=new LinearLayout.LayoutParams(-1,-2);out.topMargin=m.dp(12);
    body.addView(c,out);
  }

  private void open(Dialog d,String title,Build build,int y){
    LinearLayout p=page(d,title);
    ScrollView s=(ScrollView)p.getParent();
    build.on(p,()->open(d,title,build,s.getScrollY()));
    if(y>0)s.post(()->s.scrollTo(0,y));
  }

  private LinearLayout page(Dialog d,String title){
    LinearLayout root=m.column();root.setBackgroundColor(Main.BG);root.setFocusableInTouchMode(true);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(48),m.dp(48));lp.setMargins(m.dp(4),m.dp(8),0,0);
    root.addView(m.ibtn(R.drawable.ic_back,Main.INK,d::dismiss),lp);
    LinearLayout p=m.column();p.setPadding(m.dp(12),0,m.dp(12),m.dp(24));
    TextView t=m.text(title,34);t.setTypeface(null,1);t.setPadding(m.dp(6),m.dp(8),0,m.dp(16));p.addView(t);
    ScrollView s=new ScrollView(m);s.addView(p);root.addView(s,-1,-1);
    d.setContentView(root);
    m.chrome(d);
    d.show();return p;
  }

  private void appearance(LinearLayout p,Runnable again){
    LinearLayout c=m.column(),row=null;c.setPadding(m.dp(10),m.dp(10),m.dp(10),m.dp(10));
    for(int i=0;i<Accent.C.length;i++){
      if(i%6==0){
        TextView t=m.pages.muted(i==0?"Solid":"Mixed",13);t.setPadding(m.dp(8),m.dp(4),0,0);c.addView(t);
        row=new LinearLayout(m);c.addView(row);
      }
      int n=i;int[] k=Accent.C[i];
      ImageView v=m.img(R.drawable.ic_check,i==Accent.index(m.sp)?Color.WHITE:Color.TRANSPARENT);
      GradientDrawable x=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{k[0],k[k.length-1]});
      x.setShape(GradientDrawable.OVAL);v.setBackground(x);v.setPadding(m.dp(10),m.dp(10),m.dp(10),m.dp(10));
      v.setContentDescription(Accent.NAMES[i]+" theme");
      v.setOnClickListener(z->{m.sp.edit().putInt("theme",n).apply();m.retheme();again.run();});
      FrameLayout cell=new FrameLayout(m);cell.addView(v,new FrameLayout.LayoutParams(m.dp(40),m.dp(40),Gravity.CENTER));
      row.addView(cell,m.pages.weight(m.dp(52),0));
    }
    add(group(p,0),c);
  }

  private void downloads(LinearLayout p,Runnable again){
    LinearLayout g=group(p,0);
    LinearLayout r=item(g,"Download location",folder(),null);
    TextView s=subtitle(r);
    r.setOnClickListener(v->m.pickDir(()->s.setText(folder())));
    ImageView reset=m.ibtn(R.drawable.ic_reset,Main.SUB,()->{m.sp.edit().remove("dir").apply();s.setText(folder());});
    reset.setContentDescription("Reset to Download");r.addView(reset);
    slider(g,"Connections per download","conn",8,32);
    slider(g,"Simultaneous downloads","max",3,5);
    String[] labels=new String[RETRIES.length];
    int now=m.sp.getInt("retries",3),at=0;
    for(int i=0;i<RETRIES.length;i++){labels[i]=i==0?"Off":""+RETRIES[i];if(RETRIES[i]==now)at=i;}
    segments(g,"Retries","Automatic retries before a download is marked failed",labels,at,i->m.sp.edit().putInt("retries",RETRIES[i]).apply());
  }

  private void tabs(LinearLayout p,Runnable again){
    LinearLayout g=group(p,0);
    toggle(g,"Restore tabs on startup","Bring back the tabs you had open",m.sp.getBoolean("restore",true),on->m.sp.edit().putBoolean("restore",on).apply());
    toggle(g,"Open a new tab on startup","Start on the home page",m.sp.getBoolean("startnew",false),on->m.sp.edit().putBoolean("startnew",on).apply());
  }

  private void privacy(LinearLayout p,Runnable again){
    LinearLayout g=group(p,0);
    toggle(g,"Ad blocker","Block ads using your filter lists",m.ads.enabled,m::adblock);
    toggle(g,"Popup blocker","Ask before pages open popups",m.popups(),on->m.sp.edit().putBoolean("popups",on).apply());
    p.addView(m.pages.header("Clear data"));
    LinearLayout c=group(p,0);
    item(c,"Clear history","Visited and recently closed pages",()->m.pages.confirm("Clear history?","This cannot be undone.",()->{
      m.history.clear();m.closed.clear();
      for(Main.Tab t:m.tabs)t.w.clearHistory();
    }));
    item(c,"Clear cookies","Cookies and site storage",()->m.pages.confirm("Clear cookies?","You will be signed out of websites.",()->{
      android.webkit.CookieManager k=android.webkit.CookieManager.getInstance();
      k.removeAllCookies(x->k.flush());
      android.webkit.WebStorage.getInstance().deleteAllData();
    }));
    item(c,"Clear cache","Temporary web files",()->m.pages.confirm("Clear cache?","Pages will reload from the network.",()->m.cur.w.clearCache(true)));
  }

  private void engines(LinearLayout p,Runnable again){
    LinearLayout g=group(p,0);
    LinearLayout card=m.column();card.setPadding(m.dp(16),m.dp(16),m.dp(16),m.dp(16));
    LinearLayout head=new LinearLayout(m);head.setGravity(Gravity.CENTER_VERTICAL);
    head.addView(badge(R.drawable.ic_bolt,8,.09f,Accent.mix(.42f),shade(.7f)),m.dp(44),m.dp(44));
    LinearLayout col=m.column();col.setPadding(m.dp(10),0,0,0);
    TextView name=m.text("yt-dlp",18);name.setTypeface(medium);col.addView(name);
    TextView info=m.pages.muted("",13);col.addView(info);
    head.addView(col,new LinearLayout.LayoutParams(0,-2,1));
    card.addView(head);
    TextView about=m.pages.muted("Needed for yt-dlp sites such as Instagram and Facebook. YouTube (NewPipe) and VidSnap downloads work without it.",13);
    about.setPadding(m.dp(4),m.dp(10),m.dp(4),0);card.addView(about);
    add(g,card);
    TextView[] channels=segments(g,"Update channel",null,Packs.CHANNELS,m.sp.getInt("channel",0),i->{
      m.sp.edit().putInt("channel",i).apply();m.engines.ytdl(true,null);
    });
    LinearLayout act=m.column();act.setPadding(m.dp(16),m.dp(4),m.dp(16),m.dp(16));
    Wave wave=new Wave(m);act.addView(wave,-1,m.dp(16));
    TextView go=m.filled(act,R.drawable.ic_download,"",()->{
      if(!Packs.ready(m))Packs.install(m);
      else m.engines.ytdl(true,null);
    });
    ((LinearLayout.LayoutParams)go.getLayoutParams()).gravity=Gravity.CENTER_HORIZONTAL;
    add(g,act);

    LinearLayout r=item(group(p,12),"NewPipeExtractor",npeSub(),null);
    TextView ns=subtitle(r);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(44),m.dp(44));lp.rightMargin=m.dp(14);
    r.addView(badge(R.drawable.ic_layers,4,.11f,Accent.mix(.42f),shade(.7f)),0,lp);
    TextView check=m.pages.pill("Check",false,()->{ns.setText("Checking…");m.engines.extractor(true,()->ns.setText(npeSub()));});
    check.setTextSize(13);check.setPadding(m.dp(16),0,m.dp(16),0);
    LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,m.dp(36));cp.leftMargin=m.dp(8);
    r.addView(check,cp);

    LinearLayout foot=new LinearLayout(m);foot.setGravity(Gravity.CENTER_VERTICAL);foot.setPadding(m.dp(14),m.dp(6),m.dp(14),m.dp(6));
    foot.setBackground(m.fill(Accent.mix(.11f),20));
    foot.addView(m.img(R.drawable.ic_history,Main.P),m.dp(18),m.dp(18));
    TextView note=m.pages.muted("Checked weekly",13);note.setPadding(m.dp(8),m.dp(4),0,m.dp(4));foot.addView(note);
    LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-2,-2);fp.gravity=Gravity.CENTER_HORIZONTAL;fp.topMargin=m.dp(16);
    p.addView(foot,fp);

    Runnable tick=new Runnable(){public void run(){
      boolean busy=Packs.busy||Engines.ytBusy,ready=!busy&&Packs.ready(m);
      info.setText(Packs.busy?"Downloading… "+(int)(Packs.frac*100)+"%":busy?"Updating…":ready?m.pages.ytSub():Packs.error!=null?"Failed: "+Packs.error:"Not downloaded");
      go.setText(busy?"Please wait…":ready?"Check for update":(Packs.error!=null?"Retry":"Download")+" (~"+(Packs.bytes(m)>>20)+" MB)");
      go.setEnabled(!busy);go.setAlpha(busy?.4f:1f);
      wave.setVisibility(busy?View.VISIBLE:View.GONE);
      if(busy)wave.set(Packs.frac,true);
      for(TextView t:channels){t.setEnabled(!busy);t.setAlpha(busy?.5f:1f);}
      p.postDelayed(this,250);
    }};
    tick.run();
  }

  private void updates(LinearLayout p,Runnable again){
    LinearLayout g=group(p,0);
    if(m.updater.available())item(g,"Update available: v"+m.updater.latest(),"Tap to update or ignore",()->m.updater.prompt(true));
    LinearLayout r=item(g,"Check now","Current version "+m.updater.current(),()->m.updater.check(true,()->{if(p.isAttachedToWindow())again.run();}));
    int at=every();
    TextView pick=m.text(EVERY[at],13);pick.setTextColor(Main.P);pick.setTypeface(null,1);pick.setGravity(Gravity.CENTER_VERTICAL);
    pick.setPadding(m.dp(12),0,m.dp(6),0);
    pick.setCompoundDrawablesRelativeWithIntrinsicBounds(null,null,m.ic(R.drawable.ic_expand,Main.P),null);
    pick.setBackground(m.ripple(m.fill(Color.WHITE,18)));
    pick.setContentDescription("Auto check: "+EVERY[at]);
    pick.setOnClickListener(v->{
      LinearLayout menu=m.column();menu.setPadding(0,m.dp(6),0,m.dp(6));menu.setBackground(m.fill(Color.WHITE,20));menu.setClipToOutline(true);
      PopupWindow w=new PopupWindow(menu,m.dp(180),-2,true);
      w.setBackgroundDrawable(m.fill(Color.WHITE,20));w.setElevation(m.dp(8));
      for(int k=0;k<EVERY.length;k++){
        int n=Updater.DAYS[k];
        m.pages.choice(menu,EVERY[k],k==at,()->{w.dismiss();m.sp.edit().putInt("upEvery",n).apply();again.run();});
      }
      w.showAsDropDown(v,0,0,Gravity.END);
    });
    r.addView(pick,-2,m.dp(36));
  }

  private void about(LinearLayout p,Runnable again){
    String url="https://github.com/"+Updater.REPO;
    LinearLayout g=group(p,0);
    LinearLayout app=item(g,"VidSnap "+m.updater.current(),"A video-downloading browser for Android with a built-in ad blocker. Open a page, tap the download button, pick a quality.",null);
    ImageView icon=new ImageView(m);icon.setImageResource(R.drawable.icon);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(44),m.dp(44));lp.rightMargin=m.dp(14);
    app.addView(icon,0,lp);
    item(g,"Features","Finds MP4, WebM, MOV, M4V, HLS, DASH and subtitles\nVidSnap, NewPipeExtractor and yt-dlp engines\nUp to 32 connections and 5 downloads, pause and resume\nPreview and rename before saving\nAd blocker and popup blocker\nTabs, history, bookmarks, desktop site",null);
    item(g,"Credits","NewPipeExtractor, yt-dlp, youtubedl-android, FFmpeg, AndroidX Media3, uBlock Origin, EasyList, AdGuard Filters",null);
    item(g,"GitHub repository",url,()->{m.closeDialogs();m.newTab(url);});
    TextView note=m.pages.muted("Download only content you have the right to save, and follow each site's terms.",12);
    note.setPadding(m.dp(8),m.dp(8),m.dp(8),0);p.addView(note);
  }

  private int every(){
    int days=m.sp.getInt("upEvery",7);
    return days==Updater.DAYS[1]?1:days==Updater.DAYS[2]?2:0;
  }
  private String folder(){
    String d=m.sp.getString("dir",null);
    if(d==null)return "Internal storage/Download";
    String[] p=DocumentsContract.getTreeDocumentId(Uri.parse(d)).split(":",2);
    return (p[0].equals("primary")?"Internal storage":p[0])+(p.length>1&&!p[1].isEmpty()?"/"+p[1]:"");
  }
  private String npeSub(){
    String cur=m.getString(R.string.npe),last=m.sp.getString("npeVer","");
    return last.isEmpty()||last.equals(cur)?cur+" · tap to check":last+" is out, installed "+cur+". Ships with the next app update.";
  }

  private LinearLayout group(LinearLayout p,int top){
    LinearLayout g=m.column();
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=m.dp(top);
    p.addView(g,lp);return g;
  }
  private Drawable surface(int top,int bottom){
    GradientDrawable x=m.fill(Accent.mix(.11f),0);float a=m.dp(top),b=m.dp(bottom);
    x.setCornerRadii(new float[]{a,a,a,a,b,b,b,b});return m.ripple(x);
  }
  private <T extends View> T add(LinearLayout g,T v){
    int n=g.getChildCount();
    if(n>0)g.getChildAt(n-1).setBackground(surface(n==1?28:6,6));
    v.setBackground(surface(n==0?28:6,28));
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=n==0?0:m.dp(2);
    g.addView(v,lp);return v;
  }
  private LinearLayout item(LinearLayout g,String title,String sub,Runnable click){
    LinearLayout r=new LinearLayout(m);r.setGravity(Gravity.CENTER_VERTICAL);r.setMinimumHeight(m.dp(72));
    r.setPadding(m.dp(16),m.dp(10),m.dp(14),m.dp(10));
    LinearLayout c=m.column();
    TextView a=m.text(title,16);a.setTypeface(medium);c.addView(a);
    if(sub!=null)c.addView(m.pages.muted(sub,13));
    r.addView(c,new LinearLayout.LayoutParams(0,-2,1));
    if(click!=null)r.setOnClickListener(v->click.run());
    return add(g,r);
  }
  private static TextView subtitle(LinearLayout row){return (TextView)((LinearLayout)row.getChildAt(0)).getChildAt(1);}

  private void toggle(LinearLayout g,String title,String sub,boolean on,Consumer<Boolean> set){
    LinearLayout r=item(g,title,sub,null);
    Knob k=new Knob(m,on);k.setContentDescription(on?"On":"Off");
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(m.dp(52),m.dp(32));lp.leftMargin=m.dp(12);
    r.addView(k,lp);
    boolean[] state={on};
    r.setOnClickListener(v->{
      boolean now=state[0]=!state[0];
      ValueAnimator a=ValueAnimator.ofFloat(k.at,now?1:0).setDuration(150);
      a.addUpdateListener(x->{k.at=(float)x.getAnimatedValue();k.invalidate();});
      a.start();
      k.setContentDescription(now?"On":"Off");
      set.accept(now);
    });
  }

  private TextView[] segments(LinearLayout g,String title,String sub,String[] labels,int at,IntConsumer set){
    LinearLayout c=m.column();c.setPadding(m.dp(16),m.dp(14),m.dp(16),m.dp(16));
    TextView a=m.text(title,16);a.setTypeface(medium);c.addView(a);
    if(sub!=null)c.addView(m.pages.muted(sub,13));
    LinearLayout row=new LinearLayout(m);row.setPadding(0,m.dp(10),0,0);
    TextView[] v=new TextView[labels.length];
    for(int i=0;i<labels.length;i++){
      int n=i;
      v[i]=m.text(labels[i],14);v[i].setGravity(Gravity.CENTER);v[i].setTypeface(null,1);
      v[i].setOnClickListener(x->{paint(v,n);set.accept(n);});
      row.addView(v[i],m.pages.weight(m.dp(44),i==0?0:4));
    }
    paint(v,at);
    c.addView(row);
    add(g,c);
    return v;
  }
  private void paint(TextView[] v,int on){
    for(int i=0;i<v.length;i++){
      GradientDrawable x=i==on?m.accent(28):m.fill(Accent.mix(.03f),8);
      if(i!=on){
        float a=m.dp(i==0?28:8),b=m.dp(i==v.length-1?28:8);
        x.setCornerRadii(new float[]{a,a,b,b,b,b,a,a});
      }
      v[i].setBackground(m.ripple(x));v[i].setTextColor(i==on?Color.WHITE:Main.SUB);v[i].setSelected(i==on);
    }
  }

  private void slider(LinearLayout g,String title,String key,int def,int max){
    LinearLayout c=m.column();c.setPadding(m.dp(12),m.dp(12),m.dp(12),m.dp(12));
    int v=m.sp.getInt(key,def);
    LinearLayout top=new LinearLayout(m);top.setGravity(Gravity.CENTER_VERTICAL);
    TextView a=m.text(title,16);a.setTypeface(medium);top.addView(a,m.pages.weight(-2,0));
    TextView t=m.text(""+v,14);t.setTextColor(Main.P);t.setTypeface(null,1);t.setGravity(Gravity.CENTER);
    t.setMinWidth(m.dp(40));t.setBackground(m.fill(Color.WHITE,14));
    top.addView(t);
    Slider s=new Slider(m);s.setMin(1);s.setMax(max);s.setProgress(v);s.setContentDescription(title);
    s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
      public void onProgressChanged(SeekBar b,int n,boolean user){t.setText(""+n);m.sp.edit().putInt(key,n).apply();b.invalidate();}
      public void onStartTrackingTouch(SeekBar b){}
      public void onStopTrackingTouch(SeekBar b){}
    });
    c.addView(top);
    LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,m.dp(48));lp.leftMargin=lp.rightMargin=m.dp(4);lp.topMargin=m.dp(4);
    c.addView(s,lp);
    add(g,c);
  }

  private ImageView badge(int icon,int lobes,float depth,int back,int ink){
    ImageView v=m.img(icon,ink);v.setBackground(new Blob(back,lobes,depth));
    v.setPadding(m.dp(11),m.dp(11),m.dp(11),m.dp(11));return v;
  }
  private static int shade(float k){
    int out=0xff000000;
    for(int s=0;s<24;s+=8)out|=Math.round((Main.P>>s&255)*(1-k))<<s;
    return out;
  }

  private static class Blob extends Drawable{
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final int lobes;private final float depth;
    Blob(int color,int lobes,float depth){p.setColor(color);this.lobes=lobes;this.depth=depth;}
    @Override protected void onBoundsChange(Rect b){
      path.reset();
      float r=Math.min(b.width(),b.height())/2f/(1+Math.abs(depth));
      for(int i=0;i<120;i++){
        double a=Math.PI*i/60,k=r*(1+depth*Math.cos(lobes*a));
        float x=b.exactCenterX()+(float)(k*Math.cos(a)),y=b.exactCenterY()+(float)(k*Math.sin(a));
        if(i==0)path.moveTo(x,y);else path.lineTo(x,y);
      }
      path.close();
    }
    @Override public void draw(Canvas c){c.drawPath(path,p);}
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
  }

  private static class Knob extends View{
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    float at;
    Knob(Context c,boolean on){super(c);at=on?1:0;}
    @Override protected void onDraw(Canvas c){
      float w=getWidth(),h=getHeight(),r=h/2,d=h/32;
      boolean on=at>.5f;
      p.setStyle(on?Paint.Style.FILL:Paint.Style.STROKE);p.setStrokeWidth(2*d);p.setColor(on?Main.P:OUTLINE);
      c.drawRoundRect(d,d,w-d,h-d,r,r,p);
      p.setStyle(Paint.Style.FILL);p.setColor(on?Color.WHITE:OUTLINE);
      c.drawCircle(r+(w-h)*at,r,(8+4*at)*d,p);
    }
  }
}
