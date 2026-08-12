package kr.ac.deu.cse.crs.client.view;

import kr.ac.deu.cse.crs.client.network.NetworkClient;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class MainFrame extends JFrame {
    private final CardLayout cardLayout;
    private final JPanel cardPanel;
    private final NetworkClient networkClient; // 상시 통신 객체 유지

    // 현재 로그인한 사용자 세션 정보
    private String loggedInId;
    
    // 현재 창이 위치한 모니터의 그래픽 설정을 저장 (이동 감지용)
    private GraphicsConfiguration currentGC;

    // 로그인 화면의 고정 사이즈
    private final Dimension LOGIN_SIZE = new Dimension(600, 450);

    public MainFrame(NetworkClient networkClient) {
        this.networkClient = networkClient;
        
        setTitle("강의실 예약 시스템 (CRS)");
        // 초기 사이즈는 로그인 화면 사이즈로 설정
        setSize(LOGIN_SIZE);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // 화면 중앙 배치
        
        // 초기 모니터 설정 저장
        currentGC = getGraphicsConfiguration();

        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);

        // 각 화면 패널 생성 (화면 전환과 통신, 세션을 위해 자기 자신(this)을 넘겨줌)
        LoginPanel loginPanel = new LoginPanel(this);
        StudentPanel studentPanel = new StudentPanel(this);
        ProfessorPanel professorPanel = new ProfessorPanel(this);
        TaPanel taPanel = new TaPanel(this);

        // 카드 레이아웃에 이름표 붙여서 등록
        cardPanel.add(loginPanel, "LOGIN");
        cardPanel.add(studentPanel, "STUDENT");
        cardPanel.add(professorPanel, "PROFESSOR");
        cardPanel.add(taPanel, "TA");

        add(cardPanel);
        
        // 창 이동 이벤트 리스너 추가 (모니터 간 이동 감지)
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                // 로그인 상태가 아닐 때는 크기 조절을 하지 않음
                if (loggedInId == null) return;
                
                GraphicsConfiguration newGC = getGraphicsConfiguration();
                
                // 창이 위치한 모니터가 변경되었는지 확인
                if (currentGC != newGC) {
                    currentGC = newGC; // 새 모니터 정보로 업데이트
                    resizeToMonitor(currentGC); // 새 모니터 해상도에 맞춰 크기 조절
                }
            }
        });

        // 처음 실행 시 로그인 화면이 보이도록 설정
        cardLayout.show(cardPanel, "LOGIN");
    }

    // 로그인 성공 시 세션 저장 후 패널 이동 및 크기 조절
    public void loginSuccess(String id, String role) {
        this.loggedInId = id;
        
        // 로그인 성공 시 현재 모니터 해상도에 맞춰 창 크기를 키움
        resizeToMonitor(getGraphicsConfiguration());
        
        cardLayout.show(cardPanel, role);
    }
    
    // 로그아웃 시 세션 초기화 및 로그인 화면 복귀, 크기 원상복구
    public void logout() {
        this.loggedInId = null;
        
        setExtendedState(JFrame.NORMAL);
        // 로그아웃 시 다시 작은 고정 사이즈로 복구하고 화면 중앙에 배치
        setSize(LOGIN_SIZE);
        
        setLocationRelativeTo(null);
        
        cardLayout.show(cardPanel, "LOGIN");
    }

    // 패널 전환 (단순 전환용)
    public void changePanel(String panelName) {
        cardLayout.show(cardPanel, panelName);
    }

    // 현재 모니터 해상도에 맞춰 창 크기를 조절하는 내부 메서드
    private void resizeToMonitor(GraphicsConfiguration gc) {
        // 현재 모니터의 크기 정보 (작업 표시줄 등을 제외한 실제 가용 영역)
        Insets screenInsets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        Rectangle bounds = gc.getBounds();
        
        // 가용 영역 계산
        int availableWidth = bounds.width - screenInsets.left - screenInsets.right;
        int availableHeight = bounds.height - screenInsets.top - screenInsets.bottom;
        
        // 모니터 가용 영역의 80% 크기로 설정 (원하는 비율로 수정 가능)
        int newWidth = (int) (availableWidth * 1.0);
        int newHeight = (int) (availableHeight * 1.0);
        
        setSize(newWidth, newHeight);
        
        // 크기 변경 후 창이 모니터 화면 밖으로 나가지 않도록 중앙 정렬 처리
        int x = bounds.x + (bounds.width - newWidth) / 2;
        int y = bounds.y + (bounds.height - newHeight) / 2;
        setLocation(x, y);
        
        // UI 새로고침
        revalidate();
        repaint();
    }

    public NetworkClient getNetworkClient() {
        return networkClient;
    }

    public String getLoggedInId() {
        return loggedInId;
    }
}