using System;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.Threading;
using System.Windows.Forms;

internal class StellarLink {
    [STAThread]
    static void Main() {
        bool first;
        using (var mutex = new Mutex(true, @"Local\StellarLink_18080", out first)) {
            if (!first) return;
            string folder=AppDomain.CurrentDomain.BaseDirectory;
            string node=File.ReadAllText(Path.Combine(folder,"node-path.txt")).Trim();
            using (var child = new Process())
            using (var tray = new NotifyIcon())
            using (var menu = new ContextMenuStrip()) {
                child.StartInfo = new ProcessStartInfo(node, "\""+Path.Combine(folder,"stellar-link.cjs")+"\"") {
                    WorkingDirectory=folder, UseShellExecute=false, CreateNoWindow=true
                };
                child.Start();
                EventHandler open = (s,e) => Process.Start("http://127.0.0.1:18080/");
                menu.Items.Add("Open Stellar",null,open);
                menu.Items.Add("Quit until next sign-in",null,(s,e)=>Application.Exit());
                tray.Icon=SystemIcons.Application;
                tray.Text="Stellar · Automatic USB and Wi-Fi";
                tray.ContextMenuStrip=menu;
                tray.DoubleClick+=open;
                tray.Visible=true;
                using(var timer=new System.Windows.Forms.Timer()){
                    timer.Interval=2000;
                    timer.Tick+=(s,e)=>{if(child.HasExited)Application.Exit();};
                    timer.Start();
                    try { Application.Run(); }
                    finally {
                        tray.Visible=false;
                        if(!child.HasExited) child.Kill();
                    }
                }
            }
        }
    }
}

