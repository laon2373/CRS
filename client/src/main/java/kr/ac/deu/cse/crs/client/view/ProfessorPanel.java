package kr.ac.deu.cse.crs.client.view;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * End-User(교수) 전용 자원(강의실) 예약 및 트랜잭션 라이프사이클 관리 컨트롤러 뷰 패널
 * * [Core Features]
 * 1. 메타데이터(기자재, 인원 등) 검색 조건 기반 자원 프로비저닝 조회 및 인메모리 페이징
 * 2. 자원 예약 트랜잭션 요청 및 상태 머신(State Machine) 연동 현황 실시간 모니터링
 * 3. 비즈니스 유효성 검증(Validation) 규칙 기반 예약 취소(Revoke) 처리
 */
public class ProfessorPanel extends JPanel {
    private final MainFrame mainFrame;
    private JTable roomTable;
    private DefaultTableModel tableModel;
    private DefaultTableModel statusModel; 
    
    private JComboBox<String> buildingCombo;
    private JTextField dateField; 
    private JCheckBox beamCheck, pcCheck, tvCheck, micCheck;

    // Data Pagination 영역 (인메모리 버퍼 캐시)
    private List<String[]> searchResults = new ArrayList<>();
    private int currentPage = 1;
    private final int itemsPerPage = 10;
    private JLabel pageLabel;
    private JButton prevBtn, nextBtn;

    // UI/UX 테마 스타일 에셋 가이드라인 정의
    private final Color PRIMARY_COLOR = new Color(41, 128, 185);
    private final Color DARK_TEXT_COLOR = new Color(44, 62, 80);
    private final Color BACKGROUND_COLOR = new Color(245, 247, 250);
    private final Font MAIN_FONT_BOLD = new Font("맑은 고딕", Font.BOLD, 15);
    private final Font MAIN_FONT_PLAIN = new Font("맑은 고딕", Font.PLAIN, 14);

    /**
     * 컴포넌트 초기화 및 백그라운드 워커 스케줄러 바인딩
     */
    public ProfessorPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        setLayout(new BorderLayout(15, 15));
        setBackground(BACKGROUND_COLOR);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(MAIN_FONT_BOLD);
        tabbedPane.setBackground(Color.WHITE);

        // 자원 검색 및 프로비저닝 레이어 구성
        JPanel bookingPanel = new JPanel(new BorderLayout(15, 15));
        bookingPanel.setBackground(BACKGROUND_COLOR);
        bookingPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        bookingPanel.add(createFilterPanel(), BorderLayout.NORTH);
        bookingPanel.add(createTablePanel(), BorderLayout.CENTER);

        // 트랜잭션 히스토리 현황 레이어 구성
        JPanel statusPanel = createStatusPanel();

        tabbedPane.addTab("강의실 배정/예약 신청", bookingPanel);
        tabbedPane.addTab("나의 예약 내역 확인", statusPanel);
        
        // 탭 상태 전환 리스너 바인딩 (Data Sync Trigger)
        tabbedPane.addChangeListener(e -> {
            if(tabbedPane.getSelectedIndex() == 1) refreshStatusTable();
        });

        add(tabbedPane, BorderLayout.CENTER);

        // 인증 세션 종료 컨트롤 바인딩
        JButton logoutButton = new JButton("시스템 로그아웃");
        logoutButton.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        logoutButton.setBackground(new Color(52, 73, 94));
        logoutButton.setForeground(Color.WHITE);
        logoutButton.setFocusPainted(false);
        logoutButton.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));
        logoutButton.addActionListener(e -> mainFrame.changePanel("LOGIN"));
        add(logoutButton, BorderLayout.SOUTH);
        
        // 실시간 클라이언트 Push Notification 처리를 위한 Polling 타이머 가동
        Timer alertTimer = new Timer(3000, e -> checkSystemAlerts());
        alertTimer.start();
    }

    /**
     * 실시간 Push Notification(시스템 알림) 비동기 Polling 처리 루틴
     */
    private void checkSystemAlerts() {
        if (mainFrame.getNetworkClient() == null || mainFrame.getLoggedInId() == null) return;
        String response = mainFrame.getNetworkClient().sendRequest("CHECK_ALERTS|" + mainFrame.getLoggedInId());
        if (response != null && response.startsWith("SUCCESS|") && !response.equals("SUCCESS|EMPTY")) {
            String[] messages = response.substring(8).split("@@");
            for (String msg : messages) {
                JOptionPane.showMessageDialog(this, msg, "시스템 알림", JOptionPane.WARNING_MESSAGE);
            }
            refreshStatusTable(); // 알림 소비 후 데이터 뷰 실시간 동기화
        }
    }

    /**
     * 자원 필터 레이아웃(Filter Pipeline Container) 렌더링
     */
    private JPanel createFilterPanel() {
        JPanel masterPanel = new JPanel(new BorderLayout());
        masterPanel.setBackground(BACKGROUND_COLOR);
        
        JLabel titleLabel = new JLabel("강의실 예약 시스템 (교수용)", SwingConstants.CENTER);
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 26)); titleLabel.setForeground(DARK_TEXT_COLOR);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));
        masterPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setBackground(BACKGROUND_COLOR);

        JPanel filterBox = new JPanel(new GridBagLayout());
        filterBox.setBackground(Color.WHITE);
        filterBox.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(218, 223, 230), 1),
                BorderFactory.createEmptyBorder(25, 40, 25, 40)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0; gbc.fill = GridBagConstraints.NONE; gbc.anchor = GridBagConstraints.CENTER; gbc.insets = new Insets(10, 0, 10, 0);

        // 1번 필터 라인: 위치 메타데이터 및 스케줄 타겟 설정
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        row1.setBackground(Color.WHITE);
        
        JLabel lbl1 = new JLabel("건물 선택"); lbl1.setFont(MAIN_FONT_BOLD); lbl1.setForeground(DARK_TEXT_COLOR);
        buildingCombo = new JComboBox<>(new String[]{"ALL", "정보공학관", "산학협력관", "창의관"});
        buildingCombo.setFont(MAIN_FONT_PLAIN); buildingCombo.setBackground(Color.WHITE);

        JLabel lbl2 = new JLabel("날짜 선택"); lbl2.setFont(MAIN_FONT_BOLD); lbl2.setForeground(DARK_TEXT_COLOR);
        Calendar today = Calendar.getInstance();
        String todayStr = new SimpleDateFormat("yyyy-MM-dd").format(today.getTime());
        dateField = new JTextField(todayStr, 12);
        dateField.setFont(MAIN_FONT_PLAIN); dateField.setEditable(false); 
        dateField.setBackground(new Color(240, 244, 248)); dateField.setHorizontalAlignment(JTextField.CENTER);
        dateField.setBorder(BorderFactory.createLineBorder(new Color(189, 195, 199), 1));
        dateField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                CalendarDialog cd = new CalendarDialog((Frame) SwingUtilities.getWindowAncestor(ProfessorPanel.this), dateField, "PROFESSOR");
                cd.setVisible(true);
            }
        });

        row1.add(lbl1); row1.add(buildingCombo); row1.add(lbl2); row1.add(dateField);
        gbc.gridy = 0; filterBox.add(row1, gbc);

        // 2번 필터 라인: 자원 세부 속성(Equipment Specification) 매핑
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 0));
        row2.setBackground(Color.WHITE);
        JLabel lbl3 = new JLabel("기자재 조건"); lbl3.setFont(MAIN_FONT_BOLD); lbl3.setForeground(DARK_TEXT_COLOR);
        row2.add(lbl3);
        
        beamCheck = new JCheckBox("빔 프로젝터"); pcCheck = new JCheckBox("PC");
        tvCheck = new JCheckBox("TV"); micCheck = new JCheckBox("마이크");
        JCheckBox[] checks = {beamCheck, pcCheck, tvCheck, micCheck};
        for(JCheckBox cb : checks) {
            cb.setFont(MAIN_FONT_PLAIN); cb.setBackground(Color.WHITE); cb.setForeground(DARK_TEXT_COLOR); row2.add(cb);
        }
        
        gbc.gridy = 1; filterBox.add(row2, gbc);

        // 트랜잭션 쿼리 디스패처 버튼 배치
        JButton searchButton = new JButton("강의실 조회");
        searchButton.setFont(new Font("맑은 고딕", Font.BOLD, 18));
        searchButton.setBackground(PRIMARY_COLOR); searchButton.setForeground(Color.WHITE);
        searchButton.setFocusPainted(false); searchButton.setPreferredSize(new Dimension(240, 50)); 
        searchButton.addActionListener(e -> performSearch()); 
        
        gbc.gridy = 2; gbc.insets = new Insets(20, 0, 0, 0); filterBox.add(searchButton, gbc);

        centerWrapper.add(filterBox); masterPanel.add(centerWrapper, BorderLayout.CENTER);
        return masterPanel;
    }

    /**
     * 검색 인벤토리 리스트 패널(Data Grid Layout) 구성 및 Cell Renderer 파이프라인 구축
     */
    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createLineBorder(new Color(218, 223, 230), 1));
        
        String[] columns = {"건물", "호수", "수용 인원", "구비 기자재", "예약 신청"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; } 
        };

        roomTable = new JTable(tableModel);
        roomTable.setFont(MAIN_FONT_PLAIN); roomTable.setRowHeight(45);
        roomTable.setGridColor(new Color(230, 233, 237));
        roomTable.setSelectionBackground(new Color(234, 244, 252)); roomTable.setSelectionForeground(DARK_TEXT_COLOR);
        
        roomTable.getTableHeader().setFont(new Font("맑은 고딕", Font.BOLD, 15));
        roomTable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        roomTable.getTableHeader().setBackground(new Color(240, 244, 248));
        roomTable.getTableHeader().setForeground(DARK_TEXT_COLOR); roomTable.getTableHeader().setReorderingAllowed(false);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for(int i=0; i<4; i++) roomTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        
        // 커스텀 버튼 렌더러 파이프라인 주입 및 클릭 액션 바인딩
        roomTable.getColumnModel().getColumn(4).setCellRenderer(new ButtonRenderer());
        roomTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int row = roomTable.rowAtPoint(e.getPoint());
                int col = roomTable.columnAtPoint(e.getPoint());
                if (row >= 0 && col == 4) {
                    int modelRow = roomTable.convertRowIndexToModel(row);
                    openReservationModal(modelRow);
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(roomTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scrollPane, BorderLayout.CENTER);
        
        // Pagination 컴포넌트 레이아웃 구성
        JPanel paginationPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        paginationPanel.setBackground(Color.WHITE);
        
        prevBtn = new JButton("이전"); nextBtn = new JButton("다음");
        pageLabel = new JLabel("1 / 1"); pageLabel.setFont(MAIN_FONT_BOLD);
        
        prevBtn.addActionListener(e -> { if(currentPage > 1) { currentPage--; updateTablePage(); } });
        nextBtn.addActionListener(e -> {
            int totalPages = (int) Math.ceil((double) searchResults.size() / itemsPerPage);
            if(currentPage < totalPages) { currentPage++; updateTablePage(); }
        });
        
        paginationPanel.add(prevBtn); paginationPanel.add(pageLabel); paginationPanel.add(nextBtn);
        panel.add(paginationPanel, BorderLayout.SOUTH);

        return panel;
    }

    /**
     * 예약 트랜잭션 마스터-디테일 상태 현황 패널 구성
     */
    private JPanel createStatusPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setBackground(BACKGROUND_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(BACKGROUND_COLOR);
        
        JLabel titleLabel = new JLabel("교수 연계 배정 및 예약 현황", SwingConstants.LEFT);
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 22)); titleLabel.setForeground(DARK_TEXT_COLOR);
        topPanel.add(titleLabel, BorderLayout.CENTER);
        
        JButton refreshBtn = new JButton("내역 새로고침");
        refreshBtn.setFont(MAIN_FONT_BOLD); refreshBtn.setBackground(Color.WHITE);
        refreshBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(189, 195, 199), 1), BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        refreshBtn.setFocusPainted(false); refreshBtn.addActionListener(e -> refreshStatusTable());
        topPanel.add(refreshBtn, BorderLayout.EAST);
        panel.add(topPanel, BorderLayout.NORTH);

        String[] columns = {"예약번호", "예약 날짜", "예약 강의실", "이용 시간", "승인 상태", "관리"};
        statusModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        JTable statusTable = new JTable(statusModel);
        statusTable.setFont(MAIN_FONT_PLAIN); statusTable.setRowHeight(45); statusTable.setGridColor(new Color(230, 233, 237));
        
        statusTable.getTableHeader().setFont(new Font("맑은 고딕", Font.BOLD, 15));
        statusTable.getTableHeader().setPreferredSize(new Dimension(0, 40));
        statusTable.getTableHeader().setBackground(new Color(240, 244, 248)); statusTable.getTableHeader().setForeground(DARK_TEXT_COLOR);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        for(int i=0; i<5; i++) statusTable.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        
        // 상태 전이 연산(예약 취소) 렌더러 및 유효성 필터 핸들러 바인딩
        statusTable.getColumnModel().getColumn(5).setCellRenderer(new CancelButtonRenderer());
        statusTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                int viewRow = statusTable.rowAtPoint(e.getPoint());
                int viewCol = statusTable.columnAtPoint(e.getPoint());
                if (viewRow >= 0 && viewCol >= 0) {
                    int col = statusTable.convertColumnIndexToModel(viewCol);
                    if (col == 5) { 
                        // 최종 전이 상태(TERMINATED, REJECTED) 엔티티에 대한 액션 가로채기 필터링
                        String statusStr = statusTable.getModel().getValueAt(viewRow, 4).toString();
                        if(!"예약 만료".equals(statusStr) && !"반려됨".equals(statusStr)) {
                            int modelRow = statusTable.convertRowIndexToModel(viewRow);
                            cancelReservation(modelRow); 
                        }
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(statusTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(218, 223, 230), 1));
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Data Fetching 로직: 필터 쿼리 파라미터를 파싱하여 서버에 자원 엔티티 검색(SEARCH_ROOM) 요청
     */
    private void performSearch() {
        if(mainFrame.getNetworkClient() == null) return;
        String b = buildingCombo.getSelectedItem().toString();
        List<String> eqs = new ArrayList<>();
        if(beamCheck.isSelected()) eqs.add("빔 프로젝터"); if(pcCheck.isSelected()) eqs.add("PC");
        if(tvCheck.isSelected()) eqs.add("TV"); if(micCheck.isSelected()) eqs.add("마이크");
        
        String eqStr = eqs.isEmpty() ? "NONE" : String.join(",", eqs);
        String packet = "SEARCH_ROOM|" + b + "|" + eqStr;
        String response = mainFrame.getNetworkClient().sendRequest(packet);

        searchResults.clear();
        if (response != null && response.startsWith("SUCCESS|")) {
            String data = response.substring(8);
            if (!data.equals("EMPTY")) {
                String[] rooms = data.split("@");
                for (String r : rooms) {
                    String[] cols = r.split(",");
                    if(cols.length >= 4) {
                        try {
                            // [비즈니스 도메인 규칙에 따른 정원 조정 연산 파이프라인]
                            int originalCap = Integer.parseInt(cols[2].replaceAll("[^0-9]", ""));
                            cols[2] = (originalCap / 2) + "명"; 
                        } catch (Exception ex) {}
                        searchResults.add(cols);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "조건에 맞는 강의실이 없습니다.", "알림", JOptionPane.INFORMATION_MESSAGE);
            }
        } 
        currentPage = 1; updateTablePage(); // UI 데이터 뷰 초기 페이징 동기화
    }

    /**
     * Data Pagination 로직: 인메모리 버퍼 데이터를 기반으로 오프셋 연산 후 테이블 페이징 렌더링
     */
    private void updateTablePage() {
        tableModel.setRowCount(0);
        int totalItems = searchResults.size();
        if (totalItems == 0) { pageLabel.setText("1 / 1"); return; }
        int totalPages = (int) Math.ceil((double) totalItems / itemsPerPage);
        pageLabel.setText(currentPage + " / " + totalPages);
        int startIdx = (currentPage - 1) * itemsPerPage;
        int endIdx = Math.min(startIdx + itemsPerPage, totalItems);
        for (int i = startIdx; i < endIdx; i++) {
            String[] cols = searchResults.get(i);
            tableModel.addRow(new Object[]{cols[0], cols[1], cols[2], cols[3], "예약 신청"});
        }
    }

    /**
     * Data Synchronizer 로직: 트랜잭션 마스터 서버에서 실시간 현황을 Fetching 하여 소유자 필터링 후 바인딩
     */
    private void refreshStatusTable() {
        if(mainFrame.getNetworkClient() == null) return;
        String response = mainFrame.getNetworkClient().sendRequest("VIEW_RESERVATIONS|ALL|ALL|ALL|ALL");
        statusModel.setRowCount(0);

        if (response != null && response.startsWith("SUCCESS|")) {
            String data = response.substring(8);
            if (!data.equals("EMPTY")) {
                String[] rows = data.split("@");
                String myId = mainFrame.getLoggedInId();
                for (String r : rows) {
                    String[] cols = r.split(",");
                    // 데이터 소유권 검증 (세션 토큰 ID 일치 확인)
                    if (cols.length >= 7 && cols[2].equals(myId)) { 
                        
                        String rawStatus = cols[6].trim();
                        String statusKor = rawStatus;
                        // 상태 머신 영문 토큰 매핑 파이프라인
                        if ("APPROVED".equalsIgnoreCase(rawStatus)) statusKor = "승인 완료";
                        else if ("PENDING".equalsIgnoreCase(rawStatus)) statusKor = "대기 중";
                        else if ("REJECTED".equalsIgnoreCase(rawStatus)) statusKor = "반려됨";
                        else if ("EXPIRED".equalsIgnoreCase(rawStatus)) statusKor = "예약 만료";
                        
                        statusModel.addRow(new Object[]{cols[0], cols[4], cols[1], cols[5], statusKor, "예약 취소"});
                    }
                }
            }
        }
    }

    /**
     * 비즈니스 로직: 기 생성된 트랜잭션 철회(Revoke/Cancel) 요청 및 마진 타임 Validation 체크
     */
    private void cancelReservation(int modelRow) {
        String resId = statusModel.getValueAt(modelRow, 0).toString().trim();
        String dateStr = statusModel.getValueAt(modelRow, 1).toString().trim(); 
        String timeStr = statusModel.getValueAt(modelRow, 3).toString().trim(); 
        
        try {
            // 자원 회수 정책 검증: 이용 예정 시점 10분 전 임계 구역 검증(Validation Boundary)
            String startTimeStr = timeStr.split("-")[0]; 
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date targetDate = sdf.parse(dateStr + " " + startTimeStr);
            Calendar limitCal = Calendar.getInstance(); limitCal.setTime(targetDate); limitCal.add(Calendar.MINUTE, -10); 
            
            if (new Date().after(limitCal.getTime())) {
                JOptionPane.showMessageDialog(this, "예약 취소는 시작 시간 10분 전까지만 가능합니다.", "취소 불가", JOptionPane.WARNING_MESSAGE); return; 
            }
        } catch (Exception ex) {}

        int confirm = JOptionPane.showConfirmDialog(this, "해당 예약(" + resId + ")을 정말 취소하시겠습니까?", "예약 취소", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            String response = mainFrame.getNetworkClient().sendRequest("CANCEL|" + resId);
            if (response != null && response.startsWith("SUCCESS")) {
                JOptionPane.showMessageDialog(this, "예약이 정상적으로 취소되었습니다.", "완료", JOptionPane.INFORMATION_MESSAGE);
                refreshStatusTable();
            } else {
                String errorMsg = (response != null && response.contains("|")) ? response.split("\\|")[1] : response;
                JOptionPane.showMessageDialog(this, "예약 취소에 실패했습니다.\n사유: " + errorMsg, "오류", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * 팩토리 및 라우터 로직: 선택된 자원 컨텍스트를 주입하여 트랜잭션 폼 모달 다이얼로그 라우팅 실행
     */
    private void openReservationModal(int modelRow) {
        String building = tableModel.getValueAt(modelRow, 0).toString(); 
        String roomNum = tableModel.getValueAt(modelRow, 1).toString();    
        String capacity = tableModel.getValueAt(modelRow, 2).toString(); 
        String equipment = tableModel.getValueAt(modelRow, 3).toString();
        String date = dateField.getText(); 
        String roomId = roomNum.replace("호", "").trim(); 

        ReservationDialog dialog = new ReservationDialog(
                (Frame) SwingUtilities.getWindowAncestor(ProfessorPanel.this),
                building, roomId, date, capacity, equipment, "PROFESSOR", mainFrame 
            );
        dialog.setVisible(true);
        refreshStatusTable(); // 모달 닫힌 후 엔티티 상태 값 동기화 
    }

    /**
     * UI Rendering Pipeline: 가용 자원 리스트 액션용 커스텀 버튼 컴포넌트 렌더러
     */
    class ButtonRenderer extends JButton implements TableCellRenderer {
        public ButtonRenderer() { 
            setOpaque(true); setFont(new Font("맑은 고딕", Font.BOLD, 14)); setBackground(new Color(46, 204, 113)); setForeground(Color.WHITE); setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) { setText("예약하기"); return this; }
    }
    
    /**
     * UI Rendering Pipeline: 엔티티의 현재 LifeCycle 스테이트 상태에 따른 동적 버튼 시각화 렌더러
     */
    class CancelButtonRenderer extends JButton implements TableCellRenderer {
        public CancelButtonRenderer() { 
            setOpaque(true); setFont(new Font("맑은 고딕", Font.BOLD, 14)); setBackground(new Color(231, 76, 60)); setForeground(Color.WHITE); setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) { 
            String status = (String) table.getModel().getValueAt(row, 4);
            // 비가역적 최종 상태(TERMINATED) 시각화 처리 규칙
            if ("예약 만료".equals(status) || "반려됨".equals(status)) {
                setBackground(Color.LIGHT_GRAY); 
            } else {
                setBackground(new Color(231, 76, 60));
            }
            setText("예약 취소"); return this; 
        }
    }
}