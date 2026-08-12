package kr.ac.deu.cse.crs.client.view;

import javax.swing.*;
import java.awt.*;

public class LoginPanel extends JPanel {
    private final MainFrame mainFrame;
    private JTextField idField;
    private JPasswordField pwField;
    
    public LoginPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        
        setLayout(new BorderLayout(20, 20));
        setBorder(BorderFactory.createEmptyBorder(80, 120, 80, 120));

        JLabel titleLabel = new JLabel("강의실 예약 시스템 (CRS)", SwingConstants.CENTER);
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 24));
        add(titleLabel, BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new GridLayout(3, 1, 10, 10));

        JLabel infoLabel = new JLabel("아이디와 비밀번호를 입력하세요. (자동으로 신분을 확인합니다)", SwingConstants.CENTER);
        infoLabel.setForeground(Color.GRAY);
        centerPanel.add(infoLabel);

        JPanel idPanel = new JPanel(new BorderLayout(20, 20));
        idPanel.add(new JLabel("아이디(ID) :        "), BorderLayout.WEST);
        idField = new JTextField();
        idPanel.add(idField, BorderLayout.CENTER);
        centerPanel.add(idPanel);

        JPanel pwPanel = new JPanel(new BorderLayout(20, 20));
        pwPanel.add(new JLabel("비밀번호(PW) :  "), BorderLayout.WEST);
        pwField = new JPasswordField();
        pwPanel.add(pwField, BorderLayout.CENTER);
        centerPanel.add(pwPanel);

        add(centerPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        buttonPanel.setPreferredSize(new Dimension(0, 36));
        JButton loginButton = new JButton("로그인");
        JButton signUpButton = new JButton("회원가입");
        buttonPanel.add(loginButton);
        buttonPanel.add(signUpButton);
        add(buttonPanel, BorderLayout.SOUTH);

        loginButton.addActionListener(e -> {
            String id = idField.getText().trim();
            String password = new String(pwField.getPassword()).trim();
            
            if(id.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "아이디와 비밀번호를 입력해주세요.", "경고", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 서버 전송 로직 (NetworkClient 사용)
            String request = "LOGIN|" + id + "," + password;
            String response = mainFrame.getNetworkClient().sendRequest(request);

            if (response.startsWith("SUCCESS")) {
                String serverRole = response.split("\\|")[1]; 
                JOptionPane.showMessageDialog(this, "로그인 성공! (" + serverRole + ")");
                // 메인프레임에 ID 기억시키고 화면 넘김
                mainFrame.loginSuccess(id, serverRole); 
            } else {
                String errorMsg = response.contains("|") ? response.split("\\|")[1] : "로그인에 실패했습니다.";
                JOptionPane.showMessageDialog(this, errorMsg, "로그인 실패", JOptionPane.ERROR_MESSAGE);
            }
        });

        signUpButton.addActionListener(e -> showRegisterDialog());
    }

    private void showRegisterDialog() {
        Window parentWindow = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parentWindow, "CRS 회원가입", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout(20, 20));
        dialog.setSize(380, 250);
        dialog.setLocationRelativeTo(this);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        formPanel.add(new JLabel("아이디 (학번8/교번5):"));
        JTextField regIdField = new JTextField();
        formPanel.add(regIdField);

        formPanel.add(new JLabel("비밀번호 (특문포함 8자 이상):"));
        JPasswordField regPwField = new JPasswordField();
        formPanel.add(regPwField);

        formPanel.add(new JLabel("이름:"));
        JTextField regNameField = new JTextField();
        formPanel.add(regNameField);

        dialog.add(formPanel, BorderLayout.CENTER);

        JButton submitButton = new JButton("회원가입 완료");
        submitButton.setPreferredSize(new Dimension(0, 40));
        submitButton.addActionListener(evt -> {
            String id = regIdField.getText().trim();
            String pw = new String(regPwField.getPassword()).trim();
            String name = regNameField.getText().trim();

            if (id.isEmpty() || pw.isEmpty() || name.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "모든 정보를 입력해주세요.", "경고", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // 서버 전송 로직 (NetworkClient 사용)
            String request = "SIGNUP|" + id + "," + pw + "," + name;
            String response = mainFrame.getNetworkClient().sendRequest(request);
            
            if (response.startsWith("SUCCESS")) {
                JOptionPane.showMessageDialog(this, "회원가입 성공!");
                dialog.dispose();
            } else {
                JOptionPane.showMessageDialog(dialog, response.split("\\|")[1], "가입 실패", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.add(submitButton, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }
}