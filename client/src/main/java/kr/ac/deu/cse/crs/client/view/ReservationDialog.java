package kr.ac.deu.cse.crs.client.view;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * <h2>ReservationDialog</h2>
 * 강의실 예약 신청 및 실시간 트랜잭션 유효성 검증을 수행하는 모달 다이얼로그 클래스입니다.
 * <p>
 * 주요 기능:
 * - 정규 교과과정(Block) 및 기 확정된 타임슬롯에 대한 UI 실시간 회색(비활성화) 처리
 * - 신분별(교수/학생) 권한에 따른 수용 인원 및 우선 배정 Validation 기능 지원
 * - 불법적인 타임슬롯 선택 행위에 대한 클라이언트 사이드 인터셉터(Interceptor) 처리
 * </p>
 * * @author Computer Engineering Dept.
 * @version 1.2.0 (UX & Selection Interceptor Enhanced)
 */
public class ReservationDialog extends JDialog {
    private final MainFrame mainFrame;
    private final String role;
    private final String roomInfo;
    private final String date;
    private final String capacity;
    private final int maxCapacityInt;

    private JComboBox<String> startTimeCombo;
    private JComboBox<String> endTimeCombo;
    private JTextField purposeField;
    private JTextField attendeeField;
    private JLabel remainLabel;
    private JButton submitButton;

    /** 도메인 데이터 캐싱 레이어 */
    private List<ExistingReservation> dailyReservations = new ArrayList<>();
    private List<Integer> regularLecturePeriods = new ArrayList<>();

    public ReservationDialog(Frame parent, String building, String room, String date, String capacity, String equipment, String role, MainFrame mainFrame) {
        super(parent, "예약 정보 입력", true);
        this.mainFrame = mainFrame;
        this.role = role;
        this.roomInfo = building + " " + room + "호";
        this.date = date;
        this.capacity = capacity;

        int parsedCap = 30;
        try {
            parsedCap = Integer.parseInt(capacity.replaceAll("[^0-9]", ""));
        } catch (Exception e) {}
        this.maxCapacityInt = parsedCap;

        // 인프라스트럭처 연동: 기 예약 및 정규 강의 차단(Block) 데이터 동기화 Fetching
        fetchExistingReservations();
        fetchRegularLectures();

        setSize(500, 680);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(15, 15));

        JPanel masterContentPanel = new JPanel();
        masterContentPanel.setLayout(new BoxLayout(masterContentPanel, BoxLayout.Y_AXIS));
        masterContentPanel.setBorder(BorderFactory.createEmptyBorder(25, 30, 25, 30));

        JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JLabel titleLabel = new JLabel("예약 정보 입력");
        titleLabel.setFont(new Font("맑은 고딕", Font.BOLD, 24));
        titlePanel.add(titleLabel);
        masterContentPanel.add(titlePanel);
        masterContentPanel.add(Box.createVerticalStrut(20));

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));

        infoPanel.add(createLeftAlignedLabel("예약 강의실 :  " + roomInfo, 16, true));
        infoPanel.add(Box.createVerticalStrut(8));
        infoPanel.add(createLeftAlignedLabel("예약 일자    :  " + date, 15, false));
        infoPanel.add(Box.createVerticalStrut(8));
        infoPanel.add(createLeftAlignedLabel("수용 가능 인원:  " + capacity, 15, false));
        infoPanel.add(Box.createVerticalStrut(20));

        infoPanel.add(createLeftAlignedLabel("보유 기자재 목록", 15, true));
        infoPanel.add(Box.createVerticalStrut(6));

        JPanel eqGridPanel = new JPanel();
        eqGridPanel.setLayout(new BoxLayout(eqGridPanel, BoxLayout.Y_AXIS));

        if (equipment.equals("없음") || equipment.equals("NONE") || equipment.trim().isEmpty()) {
            eqGridPanel.add(createLeftAlignedLabel(" - 비치된 기자재 없음", 14, false));
        } else {
            String[] eqItems = equipment.split(", ");
            StringBuilder row1 = new StringBuilder();
            if (eqItems.length > 0) row1.append("- ").append(eqItems[0]);
            if (eqItems.length > 1) row1.append("    - ").append(eqItems[1]);
            eqGridPanel.add(createLeftAlignedLabel(row1.toString(), 14, false));

            if (eqItems.length > 2) {
                StringBuilder row2 = new StringBuilder();
                row2.append("- ").append(eqItems[2]);
                if (eqItems.length > 3) row2.append("    - ").append(eqItems[3]);
                eqGridPanel.add(createLeftAlignedLabel(row2.toString(), 14, false));
            }
        }
        infoPanel.add(eqGridPanel);
        masterContentPanel.add(infoPanel);
        masterContentPanel.add(Box.createVerticalStrut(25));

        // 타임슬롯 기초 데이터 프로비저닝
        String[] timeSlots = {
                "1교시 (09:00~09:50)", "2교시 (10:00~10:50)", "3교시 (11:00~11:50)",
                "4교시 (12:00~12:50)", "5교시 (13:00~13:50)", "6교시 (14:00~14:50)",
                "7교시 (15:00~15:50)", "8교시 (16:00~16:50)", "9교시 (17:00~17:50)",
                "보강 (18:00~18:50)", "보강 (19:00~19:50)"
        };

        JPanel formPanel = new JPanel(new GridLayout(5, 2, 10, 15));

        JLabel l1 = new JLabel("시작 시간"); l1.setFont(new Font("맑은 고딕", Font.BOLD, 15)); formPanel.add(l1);
        startTimeCombo = new JComboBox<>(timeSlots);
        startTimeCombo.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        startTimeCombo.setRenderer(new TimeSlotRenderer()); formPanel.add(startTimeCombo);

        JLabel l2 = new JLabel("종료 시간"); l2.setFont(new Font("맑은 고딕", Font.BOLD, 15)); formPanel.add(l2);
        endTimeCombo = new JComboBox<>(timeSlots);
        endTimeCombo.setFont(new Font("맑은 고딕", Font.PLAIN, 14));
        endTimeCombo.setRenderer(new TimeSlotRenderer()); formPanel.add(endTimeCombo);

        JLabel l3 = new JLabel("사용 목적"); l3.setFont(new Font("맑은 고딕", Font.BOLD, 15)); formPanel.add(l3);
        purposeField = new JTextField("학습 세미나");
        purposeField.setFont(new Font("맑은 고딕", Font.PLAIN, 14)); formPanel.add(purposeField);

        JLabel l4 = new JLabel("사용 인원(명)"); l4.setFont(new Font("맑은 고딕", Font.BOLD, 15)); formPanel.add(l4);
        attendeeField = new JTextField("4");
        attendeeField.setFont(new Font("맑은 고딕", Font.PLAIN, 14)); formPanel.add(attendeeField);

        formPanel.add(new JLabel(""));
        remainLabel = new JLabel("수용 가능 인원 계산 중...");
        remainLabel.setFont(new Font("맑은 고딕", Font.BOLD, 13)); formPanel.add(remainLabel);

        // 입력 데이터 변화 시 실시간 인원 Validation Trigger
        attendeeField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateRemain(); }
            public void removeUpdate(DocumentEvent e) { updateRemain(); }
            public void changedUpdate(DocumentEvent e) { updateRemain(); }
        });

        masterContentPanel.add(formPanel);
        add(masterContentPanel, BorderLayout.CENTER);

        submitButton = new JButton("예약 완료 신청하기");
        submitButton.setFont(new Font("맑은 고딕", Font.BOLD, 18));
        submitButton.addActionListener(e -> handleReservationSubmit());
        add(submitButton, BorderLayout.SOUTH);

        /**
         * [UX 개선 사항] 타임슬롯 선택 인터셉터 리스너 개정
         * 콤보박스의 단순 렌더러 비활성화 스펙 한계를 극복하기 위해, 잘못된 시간 클릭 시 선택을 강제 취소하고 차단합니다.
         */
        ActionListener checkValidationTrigger = e -> {
            JComboBox<?> combo = (JComboBox<?>) e.getSource();
            int idx = combo.getSelectedIndex();
            if (idx != -1) {
                String timeStr = (String) combo.getItemAt(idx);
                boolean isLecture = regularLecturePeriods.contains(idx + 1);
                boolean disabledTime = isTimeSlotDisabled(timeStr);
                boolean isFull = isTimeSlotFull(timeStr);

                // 비활성화 및 제약 조건 대상 타임슬롯 인터셉팅
                if (isLecture || disabledTime || (isFull && !"PROFESSOR".equals(this.role))) {
                    // Swing 이벤트 스레드 안정성을 보장하기 위해 invokeLater 블록으로 비동기 상태 복구
                    SwingUtilities.invokeLater(() -> {
                        combo.removeActionListener((ActionListener) e.getSource()); // 재귀 이벤트 방지
                        combo.setSelectedIndex(-1); // 선택 초기화
                        combo.addActionListener((ActionListener) e.getSource());

                        String message = "선택하신 시간대는 예약이 불가합니다.\n";
                        if (isLecture) message += "- 행정 등록된 정규 강의 및 학사 일정 시간대";
                        else if (disabledTime) message += "- 이미 경과된 과거 시간대";
                        else if (isFull) message += "- 해당 타임슬롯 수용 인원 마감";

                        JOptionPane.showMessageDialog(this, message, "선택 제약 제어 안내", JOptionPane.WARNING_MESSAGE);
                    });
                }
            }
            evalRealtimeStatus();
        };

        startTimeCombo.addActionListener(checkValidationTrigger);
        endTimeCombo.addActionListener(checkValidationTrigger);

        // 다이얼로그 초기 구동 시 실시간 UI 상태 갱신
        evalRealtimeStatus();
    }

    private JPanel createLeftAlignedLabel(String text, int fontSize, boolean isBold) {
        JPanel wrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        JLabel lbl = new JLabel(text); lbl.setFont(new Font("맑은 고딕", isBold ? Font.BOLD : Font.PLAIN, fontSize)); wrapper.add(lbl); return wrapper;
    }

    /**
     * API 통신: 선택된 일자의 기 확정(Approved) 예약 트랜잭션 조회
     */
    private void fetchExistingReservations() {
        dailyReservations.clear();
        if (mainFrame.getNetworkClient() == null) return;

        String requestCmd = String.format("VIEW_ROOM_RESERV|%s,%s", roomInfo, date);
        String response = mainFrame.getNetworkClient().sendRequest(requestCmd);

        if (response != null && response.startsWith("SUCCESS|")) {
            String[] dataParts = response.split("\\|")[1].split(";");
            for (String part : dataParts) {
                if (part.trim().isEmpty()) continue;
                try {
                    String[] info = part.split(",");
                    String[] times = info[0].split("-");
                    int startH = Integer.parseInt(times[0].split(":")[0]);
                    int endH = Integer.parseInt(times[1].split(":")[0]);
                    int attendees = Integer.parseInt(info[1]);
                    dailyReservations.add(new ExistingReservation(startH, endH, attendees));
                } catch (Exception e) {}
            }
        }
    }

    /**
     * API 통신: 조교가 설정한 특정 일자의 정규 교과(Block) 일정 조회 및 파싱
     */
    private void fetchRegularLectures() {
        regularLecturePeriods.clear();
        if (mainFrame.getNetworkClient() == null) return;

        try {
            String packet = "GET_LECTURE|" + this.roomInfo + "," + this.date;
            String response = mainFrame.getNetworkClient().sendRequest(packet);

            if (response != null && response.startsWith("SUCCESS|")) {
                String blocked = response.split("\\|")[1];
                if (!blocked.equals("EMPTY")) {
                    for (String p : blocked.split(",")) {
                        try { regularLecturePeriods.add(Integer.parseInt(p.trim())); } catch (Exception ignored) {}
                    }
                }
            }
        } catch (Exception e) {}
    }

    /**
     * 비즈니스 로직: 동일 시간대에 중첩된 타겟 인원 합산 (동시성 제어 지원 연산)
     */
    private int getOverlappingAttendees(int selectedStartHour, int selectedEndHour) {
        int maxOverlap = 0;
        for (int hour = selectedStartHour; hour < selectedEndHour; hour++) {
            int currentHourSum = 0;
            for (ExistingReservation res : dailyReservations) {
                if (res.startHour <= hour && hour < res.endHour) currentHourSum += res.attendees;
            }
            if (currentHourSum > maxOverlap) maxOverlap = currentHourSum;
        }
        return maxOverlap;
    }

    private boolean isTimeSlotFull(String timeStr) {
        try {
            int startH = Integer.parseInt(timeStr.substring(timeStr.indexOf('(') + 1, timeStr.indexOf(':')));
            int endH = startH + 1;
            int overlap = getOverlappingAttendees(startH, endH);
            return (maxCapacityInt - overlap) <= 0;
        } catch (Exception e) { return false; }
    }

    /**
     * UI 상태 동기화: 시간대 및 인원 조건에 따른 신청 버튼 활성/비활성화 처리
     */
    private void evalRealtimeStatus() {
        int startIdx = startTimeCombo.getSelectedIndex();
        int endIdx = endTimeCombo.getSelectedIndex();

        if (startIdx == -1 || endIdx == -1) {
            remainLabel.setText("시간을 선택해주세요."); remainLabel.setForeground(Color.BLACK);
            submitButton.setEnabled(false); submitButton.setText("예약 완료 신청하기"); submitButton.setBackground(Color.LIGHT_GRAY);
            return;
        }

        String pickedStartSlot = (String) startTimeCombo.getSelectedItem();
        String pickedEndSlot = (String) endTimeCombo.getSelectedItem();

        if (isTimeSlotDisabled(pickedStartSlot)) {
            submitButton.setEnabled(false); submitButton.setText("당일 예약 불가"); submitButton.setBackground(Color.LIGHT_GRAY); remainLabel.setText("당일 예약 불가"); return;
        }

        int startH = Integer.parseInt(pickedStartSlot.substring(pickedStartSlot.indexOf('(') + 1, pickedStartSlot.indexOf(':')));
        int endH = Integer.parseInt(pickedEndSlot.substring(pickedEndSlot.indexOf('~') + 1, pickedEndSlot.lastIndexOf(':'))) + 1;

        if (startIdx > endIdx) {
            remainLabel.setText("시간 설정 오류"); remainLabel.setForeground(Color.RED); submitButton.setEnabled(false); return;
        }

        // 정규 강의 범위 충돌 검증
        boolean overlapsLecture = false;
        for (int i = startIdx; i <= endIdx; i++) {
            if (regularLecturePeriods.contains(i + 1)) { overlapsLecture = true; break; }
        }

        if (overlapsLecture) {
            submitButton.setEnabled(false); submitButton.setText("정규 강의 포함됨"); submitButton.setBackground(Color.LIGHT_GRAY);
            remainLabel.setText("정규 강의 시간은 예약 불가"); remainLabel.setForeground(Color.RED); return;
        }

        int currentlyReserved = getOverlappingAttendees(startH, endH);
        int currentBlankSeats = maxCapacityInt - currentlyReserved;

        if (currentBlankSeats <= 0) {
            if ("PROFESSOR".equals(this.role)) {
                submitButton.setEnabled(true); submitButton.setText("우선 배정 (기존 예약 취소)"); submitButton.setBackground(new Color(231, 76, 60)); submitButton.setForeground(Color.WHITE);
            } else {
                submitButton.setEnabled(false); submitButton.setText("예약 마감"); submitButton.setBackground(Color.LIGHT_GRAY);
            }
        } else {
            submitButton.setEnabled(true); submitButton.setText("예약 완료 신청하기"); submitButton.setBackground(new Color(41, 128, 185)); submitButton.setForeground(Color.WHITE);
        }
        updateRemain(currentBlankSeats);
    }

    private void updateRemain() { evalRealtimeStatus(); }

    private void updateRemain(int dynamicBlankSeats) {
        try {
            int startIdx = startTimeCombo.getSelectedIndex(); int endIdx = endTimeCombo.getSelectedIndex();
            if (startIdx == -1 || endIdx == -1) return;

            for (int i = startIdx; i <= endIdx; i++) {
                if (regularLecturePeriods.contains(i + 1)) {
                    remainLabel.setText("정규 강의 교시 포함됨"); remainLabel.setForeground(Color.RED); return;
                }
            }

            String text = attendeeField.getText().trim();
            if (text.isEmpty()) {
                if (dynamicBlankSeats <= 0 && "PROFESSOR".equals(role)) {
                    remainLabel.setText("우선 배정 가능 (Max: " + maxCapacityInt + ")"); remainLabel.setForeground(new Color(231, 76, 60));
                } else if (dynamicBlankSeats <= 0) {
                    remainLabel.setText("예약이 마감되었습니다"); remainLabel.setForeground(Color.RED);
                } else {
                    remainLabel.setText("수용 가능 인원: " + dynamicBlankSeats + "명"); remainLabel.setForeground(new Color(41, 128, 185));
                }
                return;
            }

            int input = Integer.parseInt(text);
            int finalRemain = dynamicBlankSeats - input;

            if (input <= 0) {
                remainLabel.setText("최소 1명 이상 입력하세요."); remainLabel.setForeground(Color.RED);
            } else if (finalRemain < 0) {
                if ("PROFESSOR".equals(role)) {
                    if (input > maxCapacityInt) {
                        remainLabel.setText("최대 수용 인원 초과"); remainLabel.setForeground(Color.RED); submitButton.setEnabled(false);
                    } else {
                        remainLabel.setText("우선 배정 적용 (학생 예약 취소됨)"); remainLabel.setForeground(new Color(231, 76, 60)); submitButton.setEnabled(true);
                    }
                } else {
                    remainLabel.setText("예약 마감"); remainLabel.setForeground(Color.RED); submitButton.setEnabled(false);
                }
            } else {
                remainLabel.setText("수용 가능 인원: " + finalRemain + "명"); remainLabel.setForeground(new Color(46, 204, 113));
            }
        } catch (NumberFormatException ex) {
            remainLabel.setText("숫자 포맷 오류"); remainLabel.setForeground(Color.RED);
        }
    }

    private boolean isTimeSlotDisabled(String timeStr) {
        try {
            SimpleDateFormat sdfDate = new SimpleDateFormat("yyyy-MM-dd");
            String todayStr = sdfDate.format(new Date());

            // 날짜 비교 (과거: 음수, 당일: 0, 미래: 양수)
            int compareResult = this.date.compareTo(todayStr);

            if (compareResult < 0) {
                return true; // 1. 과거 날짜는 무조건 예약 차단
            } else if (compareResult == 0) {
                // 2. 당일인 경우
                if (!"PROFESSOR".equals(this.role)) {
                    return true; // 학생은 당일 예약 전면 차단
                }

                // [추가된 로직] 교수는 당일 예약이 가능하지만, "이미 시작된 교시"는 차단
                // timeStr 예시: "1교시 (09:00~09:50)" -> 시작 시간인 "09:00"만 추출
                String startTimeStr = timeStr.substring(timeStr.indexOf('(') + 1, timeStr.indexOf('~'));

                // 현재 시간을 "HH:mm" (24시간제) 포맷으로 가져옴 (예: "09:30")
                SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm");
                String currentTimeStr = sdfTime.format(new Date());

                // 교시 시작 시간(09:00)이 현재 시간(09:30)보다 작거나 같으면 이미 지난 시간이므로 차단(true)
                if (startTimeStr.compareTo(currentTimeStr) <= 0) {
                    return true;
                }

                return false; // 아직 시작하지 않은 남은 시간대의 교시는 허용
            }

            return false; // 3. 미래 날짜는 모두 허용
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 렌더링 파이프라인: 드롭다운 내 제약 조건에 따른 시각적 회색화(Disabled) 및 라벨링 마킹 처리
     */
    class TimeSlotRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
            Component c = super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value == null) return c;

            String timeStr = value.toString();
            boolean disabledTime = isTimeSlotDisabled(timeStr);
            boolean isFull = isTimeSlotFull(timeStr);
            boolean isLecture = regularLecturePeriods.contains(index + 1);

            // 시각적 비활성화 분기 파이프라인 수립
            if (isLecture) {
                setText(timeStr + " (정규 강의 단독 선점)");
                c.setForeground(Color.GRAY);
                c.setBackground(new Color(240, 240, 240));
                setEnabled(false);
            } else if (disabledTime) {
                setText(timeStr + " (예약 불가 기간)");
                c.setForeground(Color.LIGHT_GRAY);
                c.setBackground(new Color(245, 245, 245));
                setEnabled(false);
            } else if (isFull) {
                // 이미 정원이 다 찬 슬롯에 대한 신분별 분기 렌더링
                if ("PROFESSOR".equals(role)) {
                    setText(timeStr + " (우선 배정 연산 가능)");
                    c.setForeground(new Color(231, 76, 60)); // 교수에게는 빨간색으로 시각적 힌트 제공
                    setEnabled(true);
                } else {
                    setText(timeStr + " (예약 만료 및 마감)");
                    c.setForeground(Color.GRAY);
                    c.setBackground(new Color(240, 240, 240));
                    setEnabled(false);
                }
            } else {
                c.setForeground(Color.BLACK);
                c.setBackground(Color.WHITE);
                setEnabled(true);
            }

            // 활성화된 셀 중 선택된 항목에 대한 하이라이트 복원
            if (isSelected && c.isEnabled()) {
                c.setBackground(list.getSelectionBackground());
                c.setForeground(list.getSelectionForeground());
            }

            return c;
        }
    }

    /**
     * API 통신: 폼 데이터 최종 취합 및 안전한 RESERVE 트랜잭션 패킷 발송 처리
     */
    private void handleReservationSubmit() {
        String purpose = purposeField.getText().trim();
        String attendee = attendeeField.getText().trim();

        int startIdx = startTimeCombo.getSelectedIndex();
        int endIdx = endTimeCombo.getSelectedIndex();

        if (startIdx == -1 || endIdx == -1) {
            JOptionPane.showMessageDialog(this, "시간을 선택해주세요.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
        }

        String startT = startTimeCombo.getSelectedItem().toString();
        String endT = endTimeCombo.getSelectedItem().toString();

        if (purpose.isEmpty() || attendee.isEmpty()) {
            JOptionPane.showMessageDialog(this, "입력값을 모두 채워주세요.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
        }
        if (startIdx > endIdx) {
            JOptionPane.showMessageDialog(this, "종료 시간이 시작 시간보다 빠를 수 없습니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
        }

        // 범위 기반 최종 방어 유효성 검사 루프
        for (int i = startIdx; i <= endIdx; i++) {
            if (regularLecturePeriods.contains(i + 1)) {
                JOptionPane.showMessageDialog(this, "선택하신 범위 내에 행정 선점된 정규 강의 시간이 포함되어 있어 예약이 완전 불가합니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
            }
        }

        if (isTimeSlotDisabled(startT)) {
            JOptionPane.showMessageDialog(this, "당일 및 과거 예약은 불가능합니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
        }

        int startH = Integer.parseInt(startT.substring(startT.indexOf('(') + 1, startT.indexOf(':')));
        int endH = Integer.parseInt(endT.substring(endT.indexOf('~') + 1, endT.lastIndexOf(':'))) + 1;
        int currentlyReserved = getOverlappingAttendees(startH, endH);
        int currentBlankSeats = maxCapacityInt - currentlyReserved;

        try {
            int intAttendee = Integer.parseInt(attendee);
            if (intAttendee <= 0) {
                JOptionPane.showMessageDialog(this, "사용 인원은 1명 이상이어야 합니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
            }
            if ("STUDENT".equals(this.role) && intAttendee > currentBlankSeats) {
                JOptionPane.showMessageDialog(this, "해당 시간대는 이미 정원이 마감되었습니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
            } else if (intAttendee > maxCapacityInt) {
                JOptionPane.showMessageDialog(this, "입력 인원이 해당 강의실의 수용 가능 인원(" + maxCapacityInt + "명)을 초과했습니다.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "사용 인원은 올바른 숫자로 입력해주세요.", "Validation Error", JOptionPane.WARNING_MESSAGE); return;
        }

        if (mainFrame.getNetworkClient() == null) {
            JOptionPane.showMessageDialog(this, "서버 연결에 실패했습니다.", "Network Error", JOptionPane.ERROR_MESSAGE); return;
        }

        String parsedStartTime = startT.substring(startT.indexOf('(') + 1, startT.indexOf('~'));
        String rawEndTime = endT.substring(endT.indexOf('~') + 1, endT.indexOf(')'));
        String parsedEndTime = String.format("%02d:00", Integer.parseInt(rawEndTime.substring(0, 2)) + 1);

        String timeSlot = parsedStartTime + "-" + parsedEndTime;
        String myId = mainFrame.getLoggedInId();

        // 데이터 명세 구조 기반 프로토콜 패킷 마샬링
        String packet = String.format("RESERVE|%s,%s,%s,%s,%s,%s,%s", roomInfo, myId, role, date, timeSlot, purpose, attendee);
        String response = mainFrame.getNetworkClient().sendRequest(packet);

        if (response != null && response.startsWith("SUCCESS")) {
            JOptionPane.showMessageDialog(this, "정상적으로 예약이 신청되었습니다.", "Transaction Success", JOptionPane.INFORMATION_MESSAGE); dispose();
        } else {
            String errorMsg = (response != null && response.contains("|")) ? response.split("\\|")[1] : "조건 미달";
            JOptionPane.showMessageDialog(this, "예약 신청 실패:\n" + errorMsg, "Transaction Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * [DTO] 기 예약 확정 건에 대한 로컬 연산 전용 불변 경량 객체
     */
    private static class ExistingReservation {
        final int startHour, endHour, attendees;
        public ExistingReservation(int startHour, int endHour, int attendees) { this.startHour = startHour; this.endHour = endHour; this.attendees = attendees; }
    }
}