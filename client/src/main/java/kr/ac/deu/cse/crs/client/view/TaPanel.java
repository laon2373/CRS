package kr.ac.deu.cse.crs.client.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * 조교(TA) 전용 메인 UI 패널
 * 주요 기능: 
 * 1. 학생/교수 예약 건에 대한 승인 및 반려(강제 취소)
 * 2. 일자 기반 정규 강의(예약 불가 시간) 등록 및 관리
 */
public class TaPanel extends JPanel {
    private final MainFrame mainFrame;
    private JTable reservationTable;
    private DefaultTableModel tableModel;

    private JTable regularLectureTable;
    private DefaultTableModel regularModel;
    private JComboBox<String> yearCombo, semesterCombo, lectureBuildingCombo;
    private JTextField roomField, timeField, lectureDateField;

    private final Color PRIMARY_COLOR = new Color(41, 128, 185);
    private final Color DARK_TEXT_COLOR = new Color(44, 62, 80);
    private final Color BACKGROUND_COLOR = new Color(245, 247, 250);
    private final Font MAIN_FONT_BOLD = new Font("맑은 고딕", Font.BOLD, 15);
    private final Font MAIN_FONT_PLAIN = new Font("맑은 고딕", Font.PLAIN, 14);

    public TaPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout());
        setBackground(BACKGROUND_COLOR);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(MAIN_FONT_BOLD);
        tabbedPane.setBackground(Color.WHITE);

        tabbedPane.addTab("예약 승인 및 취소", createReservationPanel());
        tabbedPane.addTab("강의 시간 관리", createLectureManagementPanel());
        
        tabbedPane.addChangeListener(e -> {
            if(tabbedPane.getSelectedIndex() == 0) refreshReservationList();
        });

        add(tabbedPane, BorderLayout.CENTER);

        JButton logoutButton = new JButton("시스템 로그아웃");
        logoutButton.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        logoutButton.setBackground(new Color(52, 73, 94));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setFocusPainted(false);
        logoutButton.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        logoutButton.addActionListener(e -> mainFrame.changePanel("LOGIN"));
        add(logoutButton, BorderLayout.SOUTH);
    }

    private JPanel createReservationPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(BACKGROUND_COLOR);

        JLabel titleLabel = new JLabel("강의실 예약 대기열 및 권한 관리", SwingConstants.LEFT);
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        titleLabel.setForeground(DARK_TEXT_COLOR);
        headerPanel.add(titleLabel, BorderLayout.CENTER);

        JButton refreshBtn = new JButton("목록 새로고침");
        refreshBtn.setFont(MAIN_FONT_BOLD);
        refreshBtn.setBackground(Color.WHITE);
        refreshBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        refreshBtn.setFocusPainted(false);
        refreshBtn.addActionListener(e -> refreshReservationList());
        headerPanel.add(refreshBtn, BorderLayout.EAST);
        
        panel.add(headerPanel, BorderLayout.NORTH);

        String[] columns = {"예약번호", "강의실", "예약자", "구분", "날짜", "시간", "상태", "승인", "반려(취소)"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        
        reservationTable = new JTable(tableModel);
        reservationTable.setFont(MAIN_FONT_PLAIN); reservationTable.setRowHeight(45);
        reservationTable.setGridColor(new Color(230, 233, 237));
        reservationTable.setSelectionBackground(new Color(234, 244, 252));
        reservationTable.setSelectionForeground(DARK_TEXT_COLOR);
        
        reservationTable.getTableHeader().setFont(new Font("맑은 고딕", Font.BOLD, 15));
        reservationTable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        reservationTable.getTableHeader().setBackground(new Color(240, 244, 248));
        reservationTable.getTableHeader().setForeground(DARK_TEXT_COLOR);
        reservationTable.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for(int i=0; i<7; i++) reservationTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        
        reservationTable.getColumnModel().getColumn(7).setCellRenderer(new ActionButtonRenderer("승인", new Color(46, 204, 113)));
        reservationTable.getColumnModel().getColumn(8).setCellRenderer(new ActionButtonRenderer("반려(취소)", new Color(231, 76, 60)));

        reservationTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int viewRow = reservationTable.rowAtPoint(e.getPoint());
                int viewCol = reservationTable.columnAtPoint(e.getPoint());
                
                if (viewRow >= 0 && viewCol >= 0) {
                    int col = reservationTable.convertColumnIndexToModel(viewCol);
                    int modelRow = reservationTable.convertRowIndexToModel(viewRow);
                    
                    if (col == 7) processReservation(modelRow, "APPROVE"); 
                    else if (col == 8) processReservation(modelRow, "REJECT"); 
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(reservationTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(218, 223, 230), 1));
        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createLectureManagementPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        JLabel titleLabel = new JLabel("학년도 및 학기별 정규 강의 시간 등록/관리", SwingConstants.LEFT);
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 22));
        titleLabel.setForeground(DARK_TEXT_COLOR);
        panel.add(titleLabel, BorderLayout.NORTH);
        
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 223, 230), 1),
                BorderFactory.createEmptyBorder(20, 30, 20, 30)
        ));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL; gbc.insets = new Insets(12, 20, 12, 20);
        
        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(createBoldLabel("학년도"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        String[] dynamicYears = new String[5];
        for(int i = 0; i < 5; i++) dynamicYears[i] = (currentYear + i) + "학년도";
        yearCombo = new JComboBox<>(dynamicYears);
        yearCombo.setFont(MAIN_FONT_PLAIN); yearCombo.setBackground(Color.WHITE);
        formPanel.add(yearCombo, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.0;
        formPanel.add(createBoldLabel("학기 구분"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        semesterCombo = new JComboBox<>(new String[]{"1학기", "2학기", "여름학기", "겨울학기"});
        semesterCombo.setFont(MAIN_FONT_PLAIN); semesterCombo.setBackground(Color.WHITE);
        formPanel.add(semesterCombo, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.0;
        formPanel.add(createBoldLabel("건물 선택"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        lectureBuildingCombo = new JComboBox<>(new String[]{"정보공학관", "산학협력관", "창의관"});
        lectureBuildingCombo.setFont(MAIN_FONT_PLAIN); lectureBuildingCombo.setBackground(Color.WHITE);
        formPanel.add(lectureBuildingCombo, gbc);
        
        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0.0;
        formPanel.add(createBoldLabel("강의실 호수"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        roomField = new JTextField(12);
        roomField.setFont(MAIN_FONT_PLAIN);
        roomField.setBorder(BorderFactory.createLineBorder(new Color(189, 195, 199)));
        formPanel.add(roomField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0.0;
        formPanel.add(createBoldLabel("날짜 선택"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        
        // 날짜 선택 팝업 연동
        String todayStr = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        lectureDateField = new JTextField(todayStr, 12);
        lectureDateField.setFont(MAIN_FONT_PLAIN);
        lectureDateField.setEditable(false);
        lectureDateField.setBorder(BorderFactory.createLineBorder(new Color(189, 195, 199)));
        lectureDateField.setBackground(new Color(240, 244, 248));
        lectureDateField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                CalendarDialog cd = new CalendarDialog((Frame) SwingUtilities.getWindowAncestor(TaPanel.this), lectureDateField, "TA");
                cd.setVisible(true);
            }
        });
        formPanel.add(lectureDateField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 0.0;
        formPanel.add(createBoldLabel("제외할 교시"), gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        timeField = new JTextField("09:00-11:50", 15);
        timeField.setFont(MAIN_FONT_PLAIN);
        timeField.setBorder(BorderFactory.createLineBorder(new Color(189, 195, 199)));
        formPanel.add(timeField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2; gbc.insets = new Insets(20, 20, 10, 20);
        
        JButton registerBtn = new JButton("정규 강의(차단 시간) 등록하기");
        registerBtn.setFont(new Font("맑은 고딕", Font.BOLD, 16));
        registerBtn.setBackground(PRIMARY_COLOR); registerBtn.setForeground(Color.WHITE);
        registerBtn.setFocusPainted(false); registerBtn.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));
        registerBtn.addActionListener(e -> registerRegularLecture());
        formPanel.add(registerBtn, gbc);

        JPanel listPanel = new JPanel(new BorderLayout(0, 10));
        listPanel.setBackground(BACKGROUND_COLOR);
        
        String[] columns = {"학년도", "학기", "건물", "호수", "날짜", "차단 시간대"};
        regularModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        regularLectureTable = new JTable(regularModel);
        regularLectureTable.setFont(MAIN_FONT_PLAIN); regularLectureTable.setRowHeight(35);
        regularLectureTable.getTableHeader().setFont(new Font("맑은 고딕", Font.BOLD, 14));
        regularLectureTable.getTableHeader().setBackground(new Color(240, 244, 248));
        
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for(int i=0; i<regularLectureTable.getColumnCount(); i++) regularLectureTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);

        JScrollPane scrollPane = new JScrollPane(regularLectureTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(218, 223, 230), 1));
        listPanel.add(scrollPane, BorderLayout.CENTER);
        
        JButton deleteBtn = new JButton("선택한 내역 삭제");
        deleteBtn.setFont(MAIN_FONT_BOLD); deleteBtn.setBackground(new Color(231, 76, 60)); deleteBtn.setForeground(Color.WHITE);
        deleteBtn.setFocusPainted(false); deleteBtn.setPreferredSize(new Dimension(0, 45));
        deleteBtn.addActionListener(e -> {
            int selectedRow = regularLectureTable.getSelectedRow();
            if (selectedRow != -1) regularModel.removeRow(selectedRow);
            else JOptionPane.showMessageDialog(this, "삭제할 정규 강의 내역을 표에서 선택해주세요.", "알림", JOptionPane.WARNING_MESSAGE);
        });
        listPanel.add(deleteBtn, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, formPanel, listPanel);
        splitPane.setDividerLocation(380); splitPane.setDividerSize(10); splitPane.setBorder(null);
        panel.add(splitPane, BorderLayout.CENTER);
        return panel;
    }

    private JLabel createBoldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(MAIN_FONT_BOLD); label.setForeground(DARK_TEXT_COLOR); return label;
    }

    private void refreshReservationList() {
        if(mainFrame.getNetworkClient() == null) return;
        String response = mainFrame.getNetworkClient().sendRequest("VIEW_RESERVATIONS|ALL|ALL|ALL|ALL");
        tableModel.setRowCount(0);

        if (response != null && response.startsWith("SUCCESS|")) {
            String data = response.substring(8);
            if (!data.equals("EMPTY")) {
                String[] rows = data.split("@");
                for (String r : rows) {
                    String[] cols = r.split(",");
                    if(cols.length >= 7) {
                        
                        String rawStatus = cols[6].trim();
                        String statusKor = rawStatus;
                        if ("APPROVED".equalsIgnoreCase(rawStatus)) statusKor = "승인 완료";
                        else if ("PENDING".equalsIgnoreCase(rawStatus)) statusKor = "대기 중";
                        else if ("REJECTED".equalsIgnoreCase(rawStatus)) statusKor = "반려됨";
                        else if ("EXPIRED".equalsIgnoreCase(rawStatus)) statusKor = "예약 만료";

                        String roleKor = cols[3].trim();
                        if ("STUDENT".equalsIgnoreCase(roleKor)) roleKor = "학생";
                        else if ("PROFESSOR".equalsIgnoreCase(roleKor)) roleKor = "교수";

                        tableModel.addRow(new Object[]{
                            cols[0], cols[1], cols[2], roleKor, cols[4], cols[5], statusKor, "승인", "반려(취소)"
                        });
                    }
                }
            }
        }
    }

    private void processReservation(int modelRow, String actionType) {
        String resId = tableModel.getValueAt(modelRow, 0).toString().trim();
        String currentStatus = tableModel.getValueAt(modelRow, 6).toString().trim();

        if (actionType.equals("APPROVE")) {
            if (!currentStatus.equals("대기 중")) {
                JOptionPane.showMessageDialog(this, "대기 중인 예약만 새로 승인 처리할 수 있습니다.", "알림", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(this, "예약번호 [" + resId + "] 건을 승인하시겠습니까?", "예약 승인", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                String response = mainFrame.getNetworkClient().sendRequest("ASSISTANT_APPROVE|" + resId);
                handleServerResponse(response, "승인");
            }
        } 
        else if (actionType.equals("REJECT")) {
            if (currentStatus.equals("반려됨") || currentStatus.equals("예약 만료")) {
                JOptionPane.showMessageDialog(this, "이미 반려되거나 만료된 예약입니다.", "알림", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            // 기존 승인 건 포함 강제 취소 및 반려 사유 기입 처리
            String reason = JOptionPane.showInputDialog(this, "해당 예약을 반려(강제 취소)할 사유를 입력하세요:\n(이 사유는 해당 학생/교수에게 팝업으로 전송됩니다)", "반려/취소 사유 입력", JOptionPane.QUESTION_MESSAGE);
            if (reason != null) {
                if (reason.trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "사유를 필수로 입력해야 처리가 완료됩니다.", "오류", JOptionPane.WARNING_MESSAGE);
                } else {
                    String response = mainFrame.getNetworkClient().sendRequest("ASSISTANT_REJECT|" + resId + "|" + reason.trim());
                    handleServerResponse(response, "반려(취소)");
                }
            }
        }
    }

    private void handleServerResponse(String response, String actionName) {
        if (response == null) {
            JOptionPane.showMessageDialog(this, "서버 응답이 없습니다. 서버 통신 상태를 확인하세요.", "오류", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (response.startsWith("SUCCESS")) {
            JOptionPane.showMessageDialog(this, "정상적으로 " + actionName + " 처리되었습니다.", "완료", JOptionPane.INFORMATION_MESSAGE);
            refreshReservationList();
        } else {
            String errorMsg = response.contains("|") ? response.split("\\|")[1] : response;
            JOptionPane.showMessageDialog(this, "처리 실패\n사유: " + errorMsg, "오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void registerRegularLecture() {
        String room = roomField.getText().trim();
        if(room.isEmpty()) {
            JOptionPane.showMessageDialog(this, "강의실 호수를 입력하세요.", "경고", JOptionPane.WARNING_MESSAGE); return;
        }
        String roomFullName = lectureBuildingCombo.getSelectedItem() + " " + room + "호";
        String selDate = lectureDateField.getText().trim();
        String times = timeField.getText().trim(); 
        
        String packet = "ADD_LECTURE|" + roomFullName + "," + selDate + "," + times;
        String response = mainFrame.getNetworkClient().sendRequest(packet);
        
        if (response != null && response.startsWith("SUCCESS")) {
            regularModel.addRow(new Object[]{
                yearCombo.getSelectedItem(), semesterCombo.getSelectedItem(), 
                lectureBuildingCombo.getSelectedItem(), room, selDate, times
            });
            JOptionPane.showMessageDialog(this, "지정하신 날짜에 정규 강의 차단 일정이 등록되었습니다.", "완료", JOptionPane.INFORMATION_MESSAGE);
            roomField.setText(""); timeField.setText("09:00-11:50");
        } else {
            JOptionPane.showMessageDialog(this, "정규 강의 등록 실패", "오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    class ActionButtonRenderer extends JButton implements TableCellRenderer {
        public ActionButtonRenderer(String text, Color bgColor) {
            setText(text); setOpaque(true); setFont(new Font("맑은 고딕", Font.BOLD, 13)); setBackground(bgColor); setForeground(Color.WHITE); setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            String status = (String) table.getModel().getValueAt(row, 6);
            
            // 상태값에 따른 버튼 UI 렌더링 분기
            if (getText().equals("승인") && !"대기 중".equals(status)) {
                setBackground(new Color(189, 195, 199)); 
            } 
            else if (getText().equals("반려(취소)") && ("반려됨".equals(status) || "예약 만료".equals(status))) {
                setBackground(new Color(189, 195, 199));
            } 
            else {
                if (getText().equals("승인")) setBackground(new Color(46, 204, 113)); 
                else setBackground(new Color(231, 76, 60));
            }
            return this;
        }
    }
}