package com.student.management.chat;

//聊天服务器管理类
// 单例模式，用于管理聊天服务器的启动和停止

public class ChatServerManager {
    private static ChatServerManager instance; //单例实例
    private ChatServer chatServer; //聊天服务器实例
    private boolean isServerRunning; //服务器运行状态标志
    
    private ChatServerManager() {
        chatServer = new ChatServer(); //创建chatsever实例
        isServerRunning = false; //初始状态为未运行
    }
    
    //获取ChatServerManager实例

    public static synchronized ChatServerManager getInstance() {
        if (instance == null) {//如果实例不存在
            instance = new ChatServerManager(); //创建新实例
        }
        return instance;//返回单例实例
    }
    
    //启动聊天服务器

    public synchronized void startServer() {
        if (!isServerRunning) {
            chatServer.start();
            isServerRunning = true;
        }
    }
    
    //停止聊天服务器

    public synchronized void stopServer() {
        if (isServerRunning) {
            chatServer.stop();
            isServerRunning = false;
        }
    }
    
    //检查服务器是否正在运行

    public boolean isServerRunning() {
        return isServerRunning;
    }
    
    //在JVM关闭时确保服务器关闭

    public static void setupShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (instance != null) {
                instance.stopServer();
                System.out.println("聊天服务器已在JVM关闭前停止");
            }
        }));
    }
} 