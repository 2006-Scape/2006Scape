// Decompiled by Jad v1.5.8f. Copyright 2001 Pavel Kouznetsov.
// Jad home page: http://www.kpdus.com/jad.html
// Decompiler options: packimports(3) 

import java.awt.BorderLayout;

import javax.swing.JFrame;

public class GameFrame extends JFrame {

    public final GameShell shell;

    public GameFrame(GameShell shell) {
        this.shell = shell;
        setTitle(ClientSettings.SERVER_NAME + " World: " + ClientSettings.SERVER_WORLD);
        setResizable(false);
        setLayout(new BorderLayout());
        add(shell, BorderLayout.CENTER);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
        transferFocus();
    }

}
