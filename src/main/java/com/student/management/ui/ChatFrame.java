package com.student.management.ui;

import com.student.management.chat.ChatClient;
import com.student.management.model.ChatMessage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

//聊天界面类
public class ChatFrame extends JFrame implements ChatClient.ChatMessageListener, ChatClient.ConnectionListener {
    private ChatClient chatClient;//聊天客户端实例
    private String username;//当前用户吗
    
    private JTextPane chatTextPane;//聊天内容显示区域
    private JTextArea messageArea;//消息输入区域
    private JButton sendButton;//发送按钮
    private JList<String> userList;//在线用户列表
    private DefaultListModel<String> userListModel; //用户列表数据模型
    private JComboBox<String> receiverCombo;//接收者选择下拉框
    private JLabel statusLabel; //状态标签
    private JButton connectButton;//连接按钮
    private JButton disconnectButton;//断开按钮
    private StyledDocument doc;//样式化文档
    
    // 文字样式
    private Style serverStyle; //服务器消息样式
    private Style userStyle;//普通用户消息样式
    private Style selfStyle;//自己消息样式
    private Style errorStyle;//错误消息样式
    private Style privateStyle;//私聊消息样式
    
    //创建聊天界面
    public ChatFrame(String username) {
        this.username = username; //设置用户名
        this.chatClient = new ChatClient();//创建聊天客户端实例
        chatClient.addMessageListener(this);//添加消息监听器
        chatClient.addConnectionListener(this);//连接消息监听器
        
        initUI(); //初始化界面
        setTitle("学生信息管理系统 - 聊天室"); //设置窗口标题
        setSize(800, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE); //关闭时释放资源
        
        // 窗口关闭事件
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (chatClient.isConnected()) {
                    chatClient.disconnect();//如果已连接则断开
                }
            }
        });
    }
    
//初始化界面
    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(5, 5));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        
        // 创建聊天记录面板
        chatTextPane = new JTextPane();//创建文本面板
        chatTextPane.setEditable(false);//设置为不可编辑
        doc = chatTextPane.getStyledDocument();//获取样式化文档
        
        // 创建样式
        createStyles();//调用创建样式方法
        
        JScrollPane chatScrollPane = new JScrollPane(chatTextPane);//添加滚动条
        chatScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);//总是显示垂直滚动条
        
        // 创建消息输入区域
        messageArea = new JTextArea(3, 20);
        messageArea.setLineWrap(true);//自动换行
        messageArea.setWrapStyleWord(true);//按单词换行
        JScrollPane messageScrollPane = new JScrollPane(messageArea);//添加滚动条
        
        // 发送消息的按钮
        sendButton = new JButton("发送");
        sendButton.setEnabled(false); //初始不可用
        
        // 添加Enter发送消息功能
        messageArea.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !e.isShiftDown()) {
                    e.consume(); // 阻止默认的换行行为
                    sendMessage();//调用发送消息方法
                }
            }
        });
        
        // 发送按钮事件
        sendButton.addActionListener(e -> sendMessage());
        
        // 创建底部面板
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.add(messageScrollPane, BorderLayout.CENTER); //添加消息输入区域
        bottomPanel.add(sendButton, BorderLayout.EAST);//添加发送按钮
        
        // 创建用户列表面板
        userListModel = new DefaultListModel<>();//创建列表模型
        userList = new JList<>(userListModel);//创建呢列表组件
        JScrollPane userScrollPane = new JScrollPane(userList);//添加滚动条
        userScrollPane.setPreferredSize(new Dimension(150, 0));
        
        TitledBorder usersBorder = BorderFactory.createTitledBorder("在线用户");//创建带标题边框
        userScrollPane.setBorder(usersBorder);//设置边框
        
        // 创建右侧面板
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.add(userScrollPane, BorderLayout.CENTER);//添加用户列表
        
        // 创建消息发送目标选择
        JPanel receiverPanel = new JPanel(new BorderLayout());
        receiverPanel.setBorder(new EmptyBorder(5, 0, 0, 0));
        
        JLabel receiverLabel = new JLabel("发送给:");
        receiverCombo = new JComboBox<>(new String[]{"所有人"});//初始只有“所有人选项”
        receiverPanel.add(receiverLabel, BorderLayout.WEST);//添加标签
        receiverPanel.add(receiverCombo, BorderLayout.CENTER);//添加下拉框
        
        rightPanel.add(receiverPanel, BorderLayout.SOUTH);//将接受者面板添加到右侧面板底部
        
        // 创建连接状态面板
        JPanel statusPanel = new JPanel(new BorderLayout(5, 5));
        statusLabel = new JLabel("未连接", JLabel.LEFT);//状态标签
        connectButton = new JButton("连接");//连接按钮
        disconnectButton = new JButton("断开");//断开按钮
        disconnectButton.setEnabled(false);//初始不可用
        
        JPanel connectionButtons = new JPanel(new GridLayout(1, 2, 5, 0));//按钮面板
        connectionButtons.add(connectButton);//添加连接按钮
        connectionButtons.add(disconnectButton);//添加断开按钮
        
        statusPanel.add(statusLabel, BorderLayout.CENTER);//添加状态标签
        statusPanel.add(connectionButtons, BorderLayout.EAST);//添加按钮面板
        
        // 连接按钮事件
        connectButton.addActionListener(e -> {
            if (chatClient.connect(username)) {//尝试连接
                statusLabel.setText("正在连接...");
                connectButton.setEnabled(false);//连接后禁用连接按钮
            }
        });
        
        // 断开连接按钮事件
        disconnectButton.addActionListener(e -> {
            chatClient.disconnect();//断开连接
            disconnectButton.setEnabled(false);//禁用断开按钮
            statusLabel.setText("正在断开连接...");
        });
        
        // 用户列表点击事件 - 设置私聊对象
        userList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {//双击事件
                    String selectedUser = userList.getSelectedValue();//获取选中的对象
                    if (selectedUser != null && !selectedUser.equals(username)) {
                        receiverCombo.setSelectedItem(selectedUser);//设置为私聊对象
                    }
                }
            }
        });
        
        // 添加到主面板
        mainPanel.add(chatScrollPane, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        mainPanel.add(rightPanel, BorderLayout.EAST);
        mainPanel.add(statusPanel, BorderLayout.NORTH);
        
        add(mainPanel);
    }
    
    //创建文本样式
    private void createStyles() {
        serverStyle = chatTextPane.addStyle("Server", null);
        StyleConstants.setForeground(serverStyle, Color.BLUE);
        StyleConstants.setBold(serverStyle, true);
        
        userStyle = chatTextPane.addStyle("User", null);
        StyleConstants.setForeground(userStyle, Color.BLACK);
        StyleConstants.setBold(userStyle, true);
        
        selfStyle = chatTextPane.addStyle("Self", null);
        StyleConstants.setForeground(selfStyle, new Color(0, 128, 0)); // 深绿色
        StyleConstants.setBold(selfStyle, true);
        
        errorStyle = chatTextPane.addStyle("Error", null);
        StyleConstants.setForeground(errorStyle, Color.RED);
        StyleConstants.setBold(errorStyle, true);
        
        privateStyle = chatTextPane.addStyle("Private", null);
        StyleConstants.setForeground(privateStyle, new Color(128, 0, 128)); // 紫色
        StyleConstants.setBold(privateStyle, true);
    }
    
    //发送消息
    private void sendMessage() {
        if (!chatClient.isConnected() || messageArea.getText().trim().isEmpty()) {
            return;//未连接或空消息则不能发送
        }
        
        String message = messageArea.getText().trim();//获取消息内容
        String receiver = receiverCombo.getSelectedItem().toString();//获取接受者
        
        if (receiver.equals("所有人")) {
            chatClient.sendPublicMessage(message);//发送公共消息
        } else {
            chatClient.sendPrivateMessage(receiver, message);//发送私聊消息
        }
        
        messageArea.setText("");//清空输入框
        messageArea.requestFocus();//焦点回到输入框
    }
    
    //将消息添加到聊天区域

    private void appendMessage(String prefix, String message, Style style) {
        try {
            doc.insertString(doc.getLength(), prefix + message + "\n", style);//插入带样式的文本
            chatTextPane.setCaretPosition(doc.getLength());//滚动到最后
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }
    
 //更新用户列表下拉框
    private void updateReceiverCombo(List<String> users) {
        String selectedItem = receiverCombo.getSelectedItem() != null ? 
                receiverCombo.getSelectedItem().toString() : "所有人";
        
        receiverCombo.removeAllItems();//清空下拉框
        receiverCombo.addItem("所有人");//“所有人”选项
        
        for (String user : users) {
            if (!user.equals(username)) { // 不添加自己
                receiverCombo.addItem(user);
            }
        }
        
        // 尝试恢复之前选择的用户
        for (int i = 0; i < receiverCombo.getItemCount(); i++) {
            if (receiverCombo.getItemAt(i).equals(selectedItem)) {
                receiverCombo.setSelectedIndex(i);//恢复选中项
                break;
            }
        }
    }
    
    // ChatMessageListener 接口实现
    @Override
    public void onMessageReceived(ChatMessage message) {
        SwingUtilities.invokeLater(() -> {//在事件分发线程执行
            String sender = message.getSender();
            String content = message.getContent();
            String prefix = "";
            Style style = null;
            
            switch (message.getType()) {
                case PUBLIC_MESSAGE://公共消息
                    if (sender.equals("服务器")) {
                        prefix = "[系统消息] ";
                        style = serverStyle;
                    } else if (sender.equals(username)) {//自己发送的消息
                        prefix = "[我] ";
                        style = selfStyle;
                    } else {//其他用户的消息
                        prefix = "[" + sender + "] ";
                        style = userStyle;
                    }
                    break;
                    
                case PRIVATE_MESSAGE://私聊消息
                    if (sender.equals(username)) {//自己发送的私聊
                        prefix = "[私聊->'" + message.getReceiver() + "'] ";
                    } else { //接收的私聊
                        prefix = "[私聊来自'" + sender + "'] ";
                    }
                    style = privateStyle;
                    break;
                    
                default:
                    break;
            }
            
            appendMessage(prefix, content, style);//添加消息收到聊天区域
        });
    }
    
    @Override
    public void onErrorReceived(ChatMessage message) {
        SwingUtilities.invokeLater(() -> {
            appendMessage("[错误] ", message.getContent(), errorStyle);//显示错误消息
        });
    }
    
    @Override
    public void onUserListUpdated(List<String> users) {
        SwingUtilities.invokeLater(() -> {
            // 更新用户列表模型
            userListModel.clear();
            for (String user : users) {
                userListModel.addElement(user);//添加用户到列表
            }
            
            // 更新接收者下拉框
            updateReceiverCombo(users);
        });
    }
    
    // ConnectionListener 接口实现
    @Override
    public void onConnected() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("已连接");//更新状态
            connectButton.setEnabled(false);//禁用连接按钮
            disconnectButton.setEnabled(true);//启用断开按钮
            sendButton.setEnabled(true);//启用发送按钮
            messageArea.setEnabled(true);//启用输入框
            receiverCombo.setEnabled(true);//启用下拉框
            appendMessage("[系统消息] ", "已连接到聊天服务器", serverStyle);//显示连接按钮
        });
    }
    
    @Override
    public void onDisconnected() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("未连接");//更新状态
            connectButton.setEnabled(true);//启用连接按钮
            disconnectButton.setEnabled(false);//禁用断开按钮
            sendButton.setEnabled(false);//禁用发送按钮
            messageArea.setEnabled(false);//禁用输入框
            receiverCombo.setEnabled(false);//禁用下拉框
            userListModel.clear();//清空用户列表
            appendMessage("[系统消息] ", "已断开与聊天服务器的连接", serverStyle);//显示断开连接
        });
    }
    
    @Override
    public void onConnectionError(String errorMessage) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("连接错误");//更新状态
            connectButton.setEnabled(true);//启用连接按钮
            disconnectButton.setEnabled(false);//禁用断开按钮
            sendButton.setEnabled(false);//禁用发送按钮
            messageArea.setEnabled(false);//禁用输入框
            receiverCombo.setEnabled(false);//禁用下拉框
            appendMessage("[错误] ", "连接错误: " + errorMessage, errorStyle);//显示错误消息
        });
    }
    
    @Override
    public void onConnectionFailed(String errorMessage) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("连接失败");//更新状态
            connectButton.setEnabled(true);//启用连接按钮
            disconnectButton.setEnabled(false);//禁用断开按钮
            appendMessage("[错误] ", "连接失败: " + errorMessage, errorStyle); //显示错误消息
            //弹出错误对话框
            JOptionPane.showMessageDialog(this, "无法连接到聊天服务器: " + errorMessage, "连接失败", JOptionPane.ERROR_MESSAGE);
        });
    }
    
    //测试方法
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                //设置系统外观
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            //创建并显示聊天窗口
            ChatFrame chatFrame = new ChatFrame("测试用户");
            chatFrame.setVisible(true);
        });
    }
} 