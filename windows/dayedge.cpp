#define _WIN32_WINNT 0x0A00
#include <windows.h>
#include <shellapi.h>
#include <dwmapi.h>
#include <gdiplus.h>
#include <cmath>
#include <cwchar>
#include <initializer_list>
using namespace Gdiplus;

struct Slot { int begin, end; ARGB color; };
constexpr Slot slots[]={{480,690,0xff50cbb4},{780,1040,0xffffae69},{1140,1440,0xffbda4f5}};
int current(int m) {
    for(int i=0;i<3;i++) if(m>=slots[i].begin && m<slots[i].end) return i;
    return -1;
}
int nextUpdate(int m) {
    if(current(m)>=0) return m+1;
    for(auto s:slots) if(s.begin>m) return s.begin;
    return 1440;
}

static HWND window;
static NOTIFYICONDATAW tray{};
static UINT taskbar;
static int preview=-1;
static const wchar_t runKey[]=L"Software\\Microsoft\\Windows\\CurrentVersion\\Run";
static wchar_t command[MAX_PATH+4];

bool startup() {
    wchar_t value[MAX_PATH+4]={};
    DWORD bytes=sizeof value;
    return RegGetValueW(HKEY_CURRENT_USER,runKey,L"DayEdge",RRF_RT_REG_SZ,nullptr,value,&bytes)==0
        && !_wcsicmp(value,command);
}
bool setStartup(bool enable) {
    if(!enable) return RegDeleteKeyValueW(HKEY_CURRENT_USER,runKey,L"DayEdge")==0;
    return RegSetKeyValueW(HKEY_CURRENT_USER,runKey,L"DayEdge",REG_SZ,command,
        DWORD((wcslen(command)+1)*sizeof(wchar_t)))==0;
}

void symbol(Graphics& g,int i) {
    SolidBrush b(slots[i].color);
    if(i==0) {
        GraphicsPath leaf;
        leaf.AddBezier(-6,6,-11,-5,-1,-7,8,-9);
        leaf.AddBezier(8,-9,8,1,5,10,-6,6);
        g.FillPath(&b,&leaf);
        Pen vein(Color(0xff193b40),1.4f);
        g.DrawLine(&vein,-6,6,5,-6);
        g.DrawLine(&vein,-2,2,-2,-3);
        g.DrawLine(&vein,0,0,4,0);
        Pen stem(Color(0xff92efd2),1.6f);
        g.DrawLine(&stem,-8,9,-5,5);
    } else if(i==1) {
        GraphicsPath petal;
        petal.AddBezier(0,0,-8,-7,-1,-12,2,-9);
        petal.AddBezier(2,-9,5,-6,2,-2,0,0);
        Pen rim(Color(0xff9fbfb6),0.65f);
        auto state=g.Save();
        for(int layer=0;layer<2;layer++) {
            b.SetColor(Color(layer?0xfffffff8:0xffe0ede7));
            for(int k=0;k<7;k++) {
                g.FillPath(&b,&petal);
                g.DrawPath(&rim,&petal);
                g.RotateTransform(360.f/7);
            }
            g.RotateTransform(180.f/7);
            g.ScaleTransform(.62f,.62f);
        }
        g.Restore(state);
        b.SetColor(Color(0xffffca68));
        g.FillEllipse(&b,-2,-2,4,4);
    } else {
        g.FillEllipse(&b,-10,-9,19,19);
        b.SetColor(Color(0xff211e35));
        g.FillEllipse(&b,-4,-12,17,17);
        Point star[]={{5,-10},{6,-6},{10,-5},{6,-4},{5,0},{4,-4},{0,-5},{4,-6}};
        b.SetColor(Color(0xffffedab));
        g.FillPolygon(&b,star,8);
    }
}

// Draw directly into the premultiplied DIB used by the layered window.
void paint(Bitmap& bitmap,float scale,int i,int minute) {
    Graphics g(&bitmap);
    g.Clear(Color(0,0,0,0));
    g.SetSmoothingMode(SmoothingModeAntiAlias);
    g.SetTextRenderingHint(TextRenderingHintAntiAliasGridFit);
    g.ScaleTransform(scale,scale);
    float w=bitmap.GetWidth()/scale,h=bitmap.GetHeight()/scale;
    Slot s=slots[i];
    int elapsed=minute-s.begin, duration=s.end-s.begin;
    float y=h-15-(h-30)*elapsed/duration;
    Color ink(0xff211e35);
    Pen track(ink,10), fill(Color(s.color),7), border(Color(0xc0ffffff),11);
    for(Pen* pen:{&border,&track,&fill}) {
        pen->SetStartCap(LineCapRound);
        pen->SetEndCap(LineCapRound);
        g.DrawLine(pen,w-5.5f,h-15,w-5.5f,pen==&fill?y:15.f);
    }
    SolidBrush white(Color(0xffffffff)), dark(ink);
    for(int k=1;k<=3;k++) g.FillEllipse(&white,w-7,13.5f+(h-30)*k/4,3.f,3.f);
    Pen capsule(ink,22);
    capsule.SetStartCap(LineCapRound);
    g.DrawLine(&capsule,12.f,y,w-13,y);
    g.FillEllipse(&dark,w-29,y-14,28.f,28.f);
    wchar_t text[8];
    swprintf(text,8,L"%d%%",100*elapsed/duration);
    Font font(L"Segoe UI",12,FontStyleBold,UnitPixel);
    StringFormat fmt;
    fmt.SetAlignment(StringAlignmentCenter);
    fmt.SetLineAlignment(StringAlignmentCenter);
    g.DrawString(text,-1,&font,PointF(19,y),&fmt,&white);
    g.TranslateTransform(w-15,y);
    symbol(g,i);
}

// High resolution timestamps without changing the system timer period.
double nowMs() {
    static const double msPerTick=[] {
        LARGE_INTEGER f;
        QueryPerformanceFrequency(&f);
        return 1000.0/f.QuadPart;
    }();
    LARGE_INTEGER t;
    QueryPerformanceCounter(&t);
    return t.QuadPart*msPerTick;
}
constexpr DWORD fadeMs=1800, slideMs=520;

LONG slideOffset(double elapsed,LONG width) {
    if(elapsed>=slideMs) return width;
    double t=double(elapsed)/slideMs;
    // Accelerate gently, then ease off near the edge.
    return LONG(width*t*t*(2.6-1.6*t));
}
constexpr BYTE opacity=198;

BYTE fadeAlpha(double elapsed) {
    if(elapsed>=fadeMs) return opacity;
    double t=double(elapsed)/fadeMs;
    return BYTE(opacity*t*t*(3-2*t)+0.5);
}

// Keep one painted bitmap only for the duration of each transition.
struct Frame {
    HDC dc;
    HBITMAP dib;
    HGDIOBJ old;
    POINT dst;
    SIZE size;
    double start;
    bool leaving;
    int lastAlpha=-1;
    LONG lastOffset=-1;

    void present(BYTE alpha,LONG offset=0) {
        if(lastAlpha==alpha && lastOffset==offset) return;
        lastAlpha=alpha;
        lastOffset=offset;
        // Clip at the working area edge, including on multi-monitor desktops.
        POINT position={dst.x+offset,dst.y};
        SIZE visible={size.cx-offset,size.cy};
        POINT src={};
        BLENDFUNCTION blend={AC_SRC_OVER,0,alpha,AC_SRC_ALPHA};
        UpdateLayeredWindow(window,nullptr,&position,&visible,dc,&src,0,&blend,ULW_ALPHA);
    }
    void release() {
        if(!dc) return;
        SelectObject(dc,old);
        DeleteObject(dib);
        DeleteDC(dc);
        dc=nullptr;
    }
    void tick() {
        if(!dc) return;
        auto elapsed=nowMs()-start;
        if(leaving) {
            if(elapsed>=slideMs) {
                release();
                ShowWindow(window,SW_HIDE);
            } else present(opacity,slideOffset(elapsed,size.cx));
        } else {
            present(fadeAlpha(elapsed));
            if(elapsed>=fadeMs) release();
        }
    }
};
static Frame frame{};
static int lastMinute=-1;

void render(int i,int m,bool leaving=false) {
    bool animate=leaving || !IsWindowVisible(window) || frame.dc;
    auto start=frame.dc && !frame.leaving && !leaving ? frame.start : nowMs();
    frame.release();
    RECT r{};
    SystemParametersInfoW(SPI_GETWORKAREA,0,&r,0);
    float scale=GetDpiForSystem()/96.f;
    int width=int(65*scale+.5f),height=int(fmin(490*scale,(r.bottom-r.top)*.54));
    BITMAPINFO bi{};
    bi.bmiHeader={sizeof(BITMAPINFOHEADER),width,-height,1,32,BI_RGB};
    HDC dc=CreateCompatibleDC(nullptr);
    void* bits=nullptr;
    HBITMAP dib=CreateDIBSection(dc,&bi,DIB_RGB_COLORS,&bits,nullptr,0);
    if(!dib) {
        DeleteDC(dc);
        if(leaving) ShowWindow(window,SW_HIDE);
        return;
    }
    lastMinute=m;
    HGDIOBJ old=SelectObject(dc,dib);
    {
        Bitmap bitmap(width,height,width*4,PixelFormat32bppPARGB,(BYTE*)bits);
        paint(bitmap,scale,i,m);
    }
    frame={dc,dib,old,{r.right-width,(r.top+r.bottom-height)/2},{width,height},start,leaving};
    if(animate) {
        frame.tick();
        if(leaving) return;
    }
    else {
        frame.present(opacity);
        frame.release();
    }
    SetWindowPos(window,HWND_TOPMOST,0,0,0,0,SWP_NOMOVE|SWP_NOSIZE|SWP_NOACTIVATE|SWP_SHOWWINDOW);
}

void refresh() {
    KillTimer(window,1);
    SYSTEMTIME t;
    GetLocalTime(&t);
    int m=t.wHour*60+t.wMinute;
    if(preview>=0) {
        render(current(preview),preview);
        SetTimer(window,1,15000,nullptr);
        return;
    }
    int i=current(m);
    if(i>=0) render(i,m);
    else if(IsWindowVisible(window) && lastMinute>=0 && !(frame.dc && frame.leaving))
        render(current(lastMinute),lastMinute,true);
    SetTimer(window,1,(nextUpdate(m)-m)*60000-t.wSecond*1000-t.wMilliseconds+25,nullptr);
}

void menu() {
    HMENU popup=CreatePopupMenu();
    AppendMenuW(popup,MF_STRING|(startup()?MF_CHECKED:0),1,L"登录时启动");
    AppendMenuW(popup,MF_SEPARATOR,0,nullptr);
    const wchar_t* labels[]={L"预览上午 · 薄荷叶",L"预览下午 · 茉莉",L"预览晚上 · 星月"};
    for(int i=0;i<3;i++) AppendMenuW(popup,MF_STRING,2+i,labels[i]);
    AppendMenuW(popup,MF_SEPARATOR,0,nullptr);
    AppendMenuW(popup,MF_STRING,5,L"退出时隙");
    POINT p;
    GetCursorPos(&p);
    SetForegroundWindow(window);
    int id=TrackPopupMenu(popup,TPM_RETURNCMD|TPM_RIGHTBUTTON,p.x,p.y,0,window,nullptr);
    DestroyMenu(popup);
    PostMessageW(window,WM_NULL,0,0);
    if(id==1 && !setStartup(!startup())) MessageBoxW(window,L"无法修改登录启动项",L"时隙",MB_OK);
    if(id>=2 && id<=4) {
        Slot s=slots[id-2];
        preview=s.begin+(s.end-s.begin)*2/3;
        refresh();
    }
    if(id==5) DestroyWindow(window);
}

LRESULT CALLBACK proc(HWND h,UINT msg,WPARAM wp,LPARAM lp) {
    if(msg==taskbar && taskbar) { Shell_NotifyIconW(NIM_ADD,&tray); refresh(); return 0; }
    switch(msg) {
    case WM_NCHITTEST: return HTTRANSPARENT;
    case WM_MOUSEACTIVATE: return MA_NOACTIVATE;
    case WM_APP+1:
        if(lp==WM_RBUTTONUP || lp==WM_LBUTTONUP) menu();
        return 0;
    case WM_TIMER:
    case WM_TIMECHANGE: case WM_DISPLAYCHANGE:
    case WM_SETTINGCHANGE: case WM_DPICHANGED:
        if(window) { preview=-1; refresh(); }
        return 0;
    case WM_POWERBROADCAST:
        if(wp==PBT_APMRESUMEAUTOMATIC || wp==PBT_APMRESUMESUSPEND) refresh();
        return TRUE;
    case WM_DESTROY:
        frame.release();
        Shell_NotifyIconW(NIM_DELETE,&tray);
        PostQuitMessage(0);
        return 0;
    }
    return DefWindowProcW(h,msg,wp,lp);
}

int WINAPI wWinMain(HINSTANCE instance,HINSTANCE,LPWSTR args,int) {
    if(!wcscmp(args,L"--test")) {
        if(slideOffset(0,65)!=0 || slideOffset(slideMs,65)!=65) return 7;
        for(int ms=1;ms<=int(slideMs);ms++)
            if(slideOffset(ms,65)<slideOffset(ms-1,65) || slideOffset(ms-1,65)>=65) return 8;
        if(fadeAlpha(0)!=0 || fadeAlpha(fadeMs/2)!=99 || fadeAlpha(fadeMs)!=opacity) return 5;
        for(int ms=1;ms<=int(fadeMs)+100;ms++)
            if(fadeAlpha(ms)<fadeAlpha(ms-1) || fadeAlpha(ms)>opacity) return 6;
        for(int m=0;m<1440;m++) {
            int i=m<480?-1:m<690?0:m<780?-1:m<1040?1:m<1140?-1:2;
            if(current(m)!=i || nextUpdate(m)!=(i>=0?m+1:m<480?480:m<780?780:1140)) return 1;
        }
        return 0;
    }
    HANDLE lock=CreateMutexW(nullptr,FALSE,L"Local\\cn.huangzhenyang.dayedge");
    if(!lock || GetLastError()==ERROR_ALREADY_EXISTS) return 0;
    SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2);
    wchar_t path[MAX_PATH];
    if(GetModuleFileNameW(nullptr,path,MAX_PATH)>=MAX_PATH) return 2;
    swprintf(command,MAX_PATH+4,L"\"%ls\" --login",path);
    if(!*args) {
        const wchar_t* settings=L"Software\\DayEdge";
        wchar_t last[MAX_PATH+4]={};
        DWORD bytes=sizeof last;
        RegGetValueW(HKEY_CURRENT_USER,settings,L"Path",RRF_RT_REG_SZ,nullptr,last,&bytes);
        if(_wcsicmp(last,command)) {
            if(setStartup(true)) RegSetKeyValueW(HKEY_CURRENT_USER,settings,L"Path",REG_SZ,command,
                DWORD((wcslen(command)+1)*sizeof(wchar_t)));
            else MessageBoxW(nullptr,L"无法添加登录启动项",L"时隙",MB_OK);
        }
    }
    if(!wcscmp(args,L"--preview")) preview=1377;
    GdiplusStartupInput input;
    ULONG_PTR token;
    if(GdiplusStartup(&token,&input,nullptr)!=Ok) return 3;
    WNDCLASSW wc{};
    wc.lpfnWndProc=proc;
    wc.hInstance=instance;
    wc.lpszClassName=L"DayEdgeRail";
    RegisterClassW(&wc);
    window=CreateWindowExW(WS_EX_LAYERED|WS_EX_TRANSPARENT|WS_EX_TOPMOST|WS_EX_TOOLWINDOW|WS_EX_NOACTIVATE,
        wc.lpszClassName,L"时隙 DayEdge",WS_POPUP,0,0,0,0,nullptr,nullptr,instance,nullptr);
    if(!window) return 4;
    taskbar=RegisterWindowMessageW(L"TaskbarCreated");
    tray.cbSize=sizeof tray;
    tray.hWnd=window;
    tray.uID=1;
    tray.uFlags=NIF_ICON|NIF_TIP|NIF_MESSAGE;
    tray.uCallbackMessage=WM_APP+1;
    tray.hIcon=LoadIconW(instance,MAKEINTRESOURCEW(1));
    wcscpy(tray.szTip,L"时隙 DayEdge · 点击预览或设置");
    Shell_NotifyIconW(NIM_ADD,&tray);
    refresh();
    MSG msg;
    for(;;) {
        // Wait for composition only during a transition. Otherwise sleep on messages.
        if(frame.dc) {
            if(!PeekMessageW(&msg,nullptr,0,0,PM_REMOVE)) {
                double before=nowMs();
                if(FAILED(DwmFlush()) || nowMs()-before<1.0) Sleep(8);
                frame.tick();
                continue;
            }
            if(msg.message==WM_QUIT) break;
        } else if(GetMessageW(&msg,nullptr,0,0)<=0) break;
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }
    GdiplusShutdown(token);
    CloseHandle(lock);
    return 0;
}
