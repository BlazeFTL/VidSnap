package com.blazeftl.vidsnap;

import android.view.*;
import android.widget.LinearLayout;

class SwipeBar extends LinearLayout{
  private final Main m;private final int slop;private float x,y;private boolean swiping;
  SwipeBar(Main m){super(m);this.m=m;slop=ViewConfiguration.get(m).getScaledTouchSlop();setOrientation(VERTICAL);}
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
    int a=e.getActionMasked();
    if(a==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();swiping=false;}
    else if(a==MotionEvent.ACTION_MOVE&&!swiping&&!m.bar.hasFocus()){
      float dx=Math.abs(e.getRawX()-x);
      swiping=dx>slop&&dx>Math.abs(e.getRawY()-y);
    }
    return swiping;
  }
  @Override public boolean onTouchEvent(MotionEvent e){
    int a=e.getActionMasked();
    if(a==MotionEvent.ACTION_MOVE)onInterceptTouchEvent(e);
    if(!swiping)return true;
    float dx=e.getRawX()-x;
    int i=m.tabs.indexOf(m.cur)+(dx<0?1:-1);
    boolean has=i>=0&&i<m.tabs.size();
    if(a==MotionEvent.ACTION_MOVE)m.host.setTranslationX(has?dx:dx/4);
    else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){
      if(a==MotionEvent.ACTION_UP&&has&&Math.abs(dx)>m.dp(60)){
        m.select(m.tabs.get(i));
        m.host.setTranslationX(dx<0?m.host.getWidth():-m.host.getWidth());
      }
      m.host.animate().translationX(0).setDuration(180);
      swiping=false;
    }
    return true;
  }
}
