package com.student.management.chat;

import com.student.management.model.ChatMessage;
import com.student.management.model.ChatMessage.MessageType;

import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

//聊天客户端类

public class ChatClient {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 9999;
    
    private String host;
    private int port;
    private String username;
    private Socket socket;
    private ObjectOutputStream out; //输出流，用于向服务器发送对象
    private ObjectInputStream in; //输入流，用于从服务器接收对象
    private boolean connected;
    private List<ChatMessageListener> messageListeners; //消息监听列表
    private List<ConnectionListener> connectionListeners; //连接状态监听器列表
    private List<String> onlineUsers; //在线用户列表
    
    public ChatClient() {
        this(DEFAULT_HOST, DEFAULT_PORT);
    }
    
    public ChatClient(String host, int port) {
        this.host = host;  //设置主机地址
        this.port = port; //设置端口号
        this.messageListeners = new ArrayList<>(); //初始化消息监听器列表
        this.connectionListeners = new ArrayList<>(); //初始化连接监听器列表
        this.onlineUsers = new ArrayList<>(); //初始化在线用户
        this.connected = false; //初始化状态为未连接
    }
    
//连接到聊天服务器
    public boolean connect(String username) {
        if (connected) return true; //如果已连接，直接返回true
        
        this.username = username; //设置用户名
        
        try {
            socket = new Socket(host, port); //创建Socket连接服务器
            out = new ObjectOutputStream(socket.getOutputStream()); //创建输出流
            in = new ObjectInputStream(socket.getInputStream()); //创建输入流
            
            // 发送连接消息
            ChatMessage connectMsg = new ChatMessage(username, "加入聊天", MessageType.CONNECT);
            out.writeObject(connectMsg); //发送连接消息对象
            out.flush(); //刷新输出流
            
            connected = true; //设置连接状态为已连接
            
            // 启动消息接收线程
            new Thread(this::receiveMessages).start();
            
            // 通知连接监听器
            for (ConnectionListener listener : connectionListeners) {
                listener.onConnected();
            }
            
            return true;
        } catch (IOException e) {
            System.err.println("连接服务器失败: " + e.getMessage()); //通知所有连接监听器连接失败
            for (ConnectionListener listener : connectionListeners) {
                listener.onConnectionFailed(e.getMessage());
            }
            return false;
        }
    }
//断开与聊天服务器的连接
    public void disconnect() {
        if (!connected) return; //如果未连接，直接返回
        
        try {
            connected = false; //设置连接状态为未连接
            
            // 发送断开连接消息
            if (out != null) {
                ChatMessage disconnectMsg = new ChatMessage(username, "离开聊天", MessageType.DISCONNECT);
                out.writeObject(disconnectMsg); //发送断开连接消息
                out.flush(); //刷新输出流
            }
            
            // 关闭流和Socket
            if (in != null) in.close(); //关闭输入流
            if (out != null) out.close(); //关闭输出流
            if (socket != null && !socket.isClosed()) socket.close(); //关闭socket
            
            // 通知连接监听器
            for (ConnectionListener listener : connectionListeners) {
                listener.onDisconnected();
            }
        } catch (IOException e) {
            System.err.println("断开连接异常: " + e.getMessage());
        }
    }
    
//发送公共消息
    public void sendPublicMessage(String content) {
        if (!connected) return; //如果未连接，直接返回
        
        try {
            ChatMessage message = new ChatMessage(username, content, MessageType.PUBLIC_MESSAGE);
            out.writeObject(message); //发送公共消息对象
            out.flush();
        } catch (IOException e) {
            System.err.println("发送公共消息异常: " + e.getMessage());
            handleConnectionError(e); //处理错误连接
        }
    }
    
//发送私人消息
    public void sendPrivateMessage(String receiver, String content) {
        if (!connected) return;
        
        try {
            ChatMessage message = new ChatMessage(username, receiver, content, MessageType.PRIVATE_MESSAGE);
            out.writeObject(message);
            out.flush();
        } catch (IOException e) {
            System.err.println("发送私人消息异常: " + e.getMessage());
            handleConnectionError(e);
        }
    }
    
//接受消息线程
    private void receiveMessages() {
        try {
            while (connected) { //当连接状态为真时循环接收消息
                ChatMessage message = (ChatMessage) in.readObject(); //读取消息对象
                
                // 根据消息类型处理
                switch (message.getType()) {
                    case USER_LIST:
                        // 更新在线用户列表
                        handleUserListMessage(message);
                        break;
                    case ERROR:
                        // 处理错误消息
                        for (ChatMessageListener listener : messageListeners) {
                            listener.onErrorReceived(message);
                        }
                        break;
                    case PUBLIC_MESSAGE:
                    case PRIVATE_MESSAGE:
                        // 处理聊天消息
                        for (ChatMessageListener listener : messageListeners) {
                            listener.onMessageReceived(message);
                        }
                        break;
                    default:
                        break;
                }
            }
        } catch (EOFException | SocketException e) {
            // 连接关闭
            if (connected) {
                handleConnectionError(new IOException("连接已关闭"));
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("接收消息异常: " + e.getMessage());
            handleConnectionError(e);
        }
    }
    
    //处理用户列表更新消息

    private void handleUserListMessage(ChatMessage message) {
        String userListStr = message.getContent();//获取用户列表字符串
        String[] users = userListStr.split(","); //分割字符串为数组
        
        onlineUsers.clear(); //清空当前在线用户列表
        onlineUsers.addAll(Arrays.asList(users)); //添加所有用户到列表
        
        // 通知用户列表更新
        for (ChatMessageListener listener : messageListeners) {
            listener.onUserListUpdated(onlineUsers);
        }
    }
    
    //处理连接错误
    private void handleConnectionError(Exception e) {
        if (!connected) return;
        
        connected = false; //设置连接状态为断开
        
        // 通知连接监听器
        for (ConnectionListener listener : connectionListeners) {
            listener.onConnectionError(e.getMessage());
        }
        
        // 尝试关闭资源
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException ex) {
            System.err.println("关闭资源异常: " + ex.getMessage());
        }
    }
    
    //添加消息监听器
    public void addMessageListener(ChatMessageListener listener) {
        if (!messageListeners.contains(listener)) {
            messageListeners.add(listener);
        }
    }
    
    //移除消息监听器
    public void removeMessageListener(ChatMessageListener listener) {
        messageListeners.remove(listener);
    }
    
    //添加连接监听器
    public void addConnectionListener(ConnectionListener listener) {
        if (!connectionListeners.contains(listener)) {
            connectionListeners.add(listener);
        }
    }
    
    //移除连接监听器

    public void removeConnectionListener(ConnectionListener listener) {
        connectionListeners.remove(listener);
    }
    
    //获取当前在线用户列表
    public List<String> getOnlineUsers() {
        return new ArrayList<>(onlineUsers);
    }
    
    //是否已连接

    public boolean isConnected() {
        return connected;
    }
    
    //获取用户

    public String getUsername() {
        return username;
    }
    
    //聊天消息监听器接口

    public interface ChatMessageListener {
        void onMessageReceived(ChatMessage message);
        void onErrorReceived(ChatMessage message);
        void onUserListUpdated(List<String> users);
    }
    
    //连接状态监听器接口

    public interface ConnectionListener {
        void onConnected();
        void onDisconnected();
        void onConnectionError(String errorMessage);
        void onConnectionFailed(String errorMessage);
    }
} 