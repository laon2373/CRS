package kr.ac.deu.cse.crs.client.view;

import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Calendar;

public class CalendarDialog extends JDialog {
    private String selectedDate = "";
    private final JTextField targetField;
    private final String role;
    private final Calendar cal;
    private final JPanel calendarGrid;
    private final JLabel monthLabel;

    public CalendarDialog(Frame owner, JTextField targetField, String role) {
        super(owner, "날짜 선택", true);
        this.targetField = targetField;
        this.role = role;
        this.cal = Calendar.getInstance();
        
        setSize(500, 350); // 창 크기 확대
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(15, 15));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 25, 10));
        JButton prevBtn = new JButton("<");
        prevBtn.setFont(new Font("맑은 고딕", Font.BOLD, 14));
        
        monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(new Font("맑은 고딕", Font.BOLD, 20)); // 글자 크기 확대
        
        JButton nextBtn = new JButton(">");
        nextBtn.setFont(new Font("맑은 고딕", Font.BOLD, 14));

        topPanel.add(prevBtn);
        topPanel.add(monthLabel);
        topPanel.add(nextBtn);
        add(topPanel, BorderLayout.NORTH);

        JPanel dayHeaderPanel = new JPanel(new GridLayout(1, 7));
        String[] days = {"일", "월", "화", "수", "목", "금", "토"};
        for (String d : days) {
            JLabel lbl = new JLabel(d, SwingConstants.CENTER);
            lbl.setFont(new Font("맑은 고딕", Font.BOLD, 15)); // 글자 크기 확대
            if (d.equals("일")) lbl.setForeground(Color.RED);
            else if (d.equals("토")) lbl.setForeground(Color.BLUE);
            dayHeaderPanel.add(lbl);
        }

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        centerPanel.add(dayHeaderPanel, BorderLayout.NORTH);

        calendarGrid = new JPanel(new GridLayout(0, 7, 5, 5)); // 여백 추가
        centerPanel.add(calendarGrid, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        prevBtn.addActionListener(e -> { cal.add(Calendar.MONTH, -1); drawCalendar(); });
        nextBtn.addActionListener(e -> { cal.add(Calendar.MONTH, 1); drawCalendar(); });

        drawCalendar();
    }

    private void drawCalendar() {
        calendarGrid.removeAll();
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy년 MM월");
        monthLabel.setText(sdf.format(cal.getTime()));

        Calendar tempCal = (Calendar) cal.clone();
        tempCal.set(Calendar.DAY_OF_MONTH, 1);
        int startDayOfWeek = tempCal.get(Calendar.DAY_OF_WEEK) - 1;
        int maxDay = tempCal.getActualMaximum(Calendar.DAY_OF_MONTH);

        for (int i = 0; i < startDayOfWeek; i++) {
            calendarGrid.add(new JLabel(""));
        }

        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        for (int day = 1; day <= maxDay; day++) {
            final int currentDay = day;
            JButton dayBtn = new JButton(String.valueOf(day));
            dayBtn.setFont(new Font("Arial", Font.BOLD, 14)); // 버튼 글자 확대
            dayBtn.setBackground(Color.WHITE);

            Calendar btnCal = (Calendar) cal.clone();
            btnCal.set(Calendar.DAY_OF_MONTH, currentDay);
            btnCal.set(Calendar.HOUR_OF_DAY, 0);
            btnCal.set(Calendar.MINUTE, 0);
            btnCal.set(Calendar.SECOND, 0);
            btnCal.set(Calendar.MILLISECOND, 0);

            if (btnCal.before(today)) {
                dayBtn.setEnabled(false);
                dayBtn.setBackground(new Color(230, 230, 230));
            } 
            else if ("STUDENT".equals(role) && btnCal.equals(today)) {
                dayBtn.setEnabled(false);
                dayBtn.setBackground(new Color(230, 230, 230));
                dayBtn.setToolTipText("학생은 최소 하루 전에 사전 신청해야 합니다.");
            }

            dayBtn.addActionListener(e -> {
                SimpleDateFormat outSdf = new SimpleDateFormat("yyyy-MM-dd");
                selectedDate = outSdf.format(btnCal.getTime());
                targetField.setText(selectedDate);
                dispose();
            });

            calendarGrid.add(dayBtn);
        }

        calendarGrid.revalidate();
        calendarGrid.repaint();
    }
}