import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static int WIDTH;
    public static int HEIGHT;

    public static void main(String[] args) {
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        WIDTH = screenSize.width;
        HEIGHT = screenSize.height;

        JFrame frame = new JFrame("2D Shooter Game");
        frame.setUndecorated(true);
        frame.setExtendedState(JFrame.MAXIMIZED_BOTH); 
        
        GamePanel panel = new GamePanel();
        frame.add(panel);
        
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }
}

// 武器與資料設定
class Weapon {
    public String name;
    public int damage;
    public long fireCooldown;

    public Weapon(String name, int damage, long fireCooldown) {
        this.name = name;
        this.damage = damage;
        this.fireCooldown = fireCooldown;
    }
}

// 子彈類別
class Bullet {
    public double x, y;
    public double dx, dy;
    public int damage;
    private double speed = 15.0; 

    public Bullet(double startX, double startY, double targetX, double targetY, int damage) {
        this.x = startX;
        this.y = startY;
        this.damage = damage;
        
        double angle = Math.atan2(targetY - startY, targetX - startX);
        this.dx = Math.cos(angle) * speed;
        this.dy = Math.sin(angle) * speed;
    }

    public void update() {
        x += dx;
        y += dy;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.YELLOW);
        g.fillOval((int)x - 3, (int)y - 3, 6, 6);
    }
    
    public boolean isOffScreen() {
        return x < 0 || x > Main.WIDTH || y < 0 || y > Main.HEIGHT;
    }
}

// 補血包（紅色愛心）類別
class HealthPack {
    public double x, y;
    public int healAmount = 20;

    public HealthPack(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.RED);
        g.fillOval((int)x - 12, (int)y - 12, 14, 14);
        g.fillOval((int)x - 2, (int)y - 12, 14, 14);
        int[] xPoints = {(int)x - 12, (int)x + 12, (int)x};
        int[] yPoints = {(int)y - 4, (int)y - 4, (int)y + 12};
        g.fillPolygon(xPoints, yPoints, 3);
        
        g.setColor(Color.WHITE);
        g.drawArc((int)x - 12, (int)y - 12, 14, 14, 45, 180);
        g.drawArc((int)x - 2, (int)y - 12, 14, 14, -45, 180);
    }
}

// 玩家類別
class Player {
    public double x = Main.WIDTH / 2.0;
    public double y = Main.HEIGHT / 2.0;
    public int hp = 100;
    public double baseSpeed = 4.0;
    
    public long lastDashTime = 0;
    public final long DASH_COOLDOWN = 5000;
    
    public long lastNovaTime = 0;
    public final long NOVA_COOLDOWN = 10000;

    public void move(boolean up, boolean down, boolean left, boolean right, boolean isSprinting) {
        double currentSpeed = isSprinting ? baseSpeed * 1.5 : baseSpeed;
        
        if (up) y -= currentSpeed;
        if (down) y += currentSpeed;
        if (left) x -= currentSpeed;
        if (right) x += currentSpeed;
        
        x = Math.max(10, Math.min(Main.WIDTH - 10, x));
        y = Math.max(10, Math.min(Main.HEIGHT - 10, y));
    }

    public void dash(boolean up, boolean down, boolean left, boolean right) {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastDashTime >= DASH_COOLDOWN) {
            int dx = 0, dy = 0;
            if (up) dy -= 1;
            if (down) dy += 1;
            if (left) dx -= 1;
            if (right) dx += 1;
            
            if (dx != 0 || dy != 0) {
                x += dx * 100; 
                y += dy * 100;
                lastDashTime = currentTime;
            }
        }
    }
    
    public boolean tryUseNova() {
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastNovaTime >= NOVA_COOLDOWN) {
            lastNovaTime = currentTime;
            return true;
        }
        return false;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.BLUE);
        g.fillRect((int)x - 10, (int)y - 10, 20, 20);
    }
}

// 敵人類別
class Enemy {
    public double x, y;
    public int maxHp;
    public int hp;
    public double speed = 1.5;

    public Enemy(double x, double y, int level) {
        this.x = x;
        this.y = y;
        this.maxHp = 50 + (level * 50);
        this.hp = maxHp;
    }

    public void update(Player player) {
        double angle = Math.atan2(player.y - y, player.x - x);
        x += Math.cos(angle) * speed;
        y += Math.sin(angle) * speed;
    }

    public void draw(Graphics2D g) {
        g.setColor(Color.RED);
        g.fillRect((int)x - 10, (int)y - 10, 20, 20);

        g.setColor(Color.RED);
        g.fillRect((int)x - 15, (int)y - 20, 30, 4);
        g.setColor(Color.GREEN);
        g.fillRect((int)x - 15, (int)y - 20, (int)(30 * (hp / (double)maxHp)), 4);
    }
}

// 遊戲管理員
class GameManager {
    public Player player = new Player();
    public List<Bullet> bullets = new ArrayList<>();
    public List<Enemy> enemies = new ArrayList<>();
    public List<HealthPack> healthPacks = new ArrayList<>();
    
    public int score = 0;
    public int endlessScore = 0; // 新增：無盡模式專用分數
    public int currentLevel = 1;
    public boolean gameOver = false;
    public boolean isGameWon = false; 
    public boolean isEndlessMode = false; // 新增：判斷是否在無盡模式
    
    public Weapon[] weapons = {
        new Weapon("步槍", 20, 300),
        new Weapon("衝鋒槍", 10, 100),
        new Weapon("狙擊槍", 500, 600) 
    };
    public int currentWeaponIndex = 0;
    
    public void restartGame() {
        player.hp = 100;
        player.x = Main.WIDTH / 2.0; 
        player.y = Main.HEIGHT / 2.0;
        player.lastDashTime = 0;
        player.lastNovaTime = 0;
        score = 0;
        endlessScore = 0;
        currentLevel = 1;
        gameOver = false;
        isGameWon = false;
        isEndlessMode = false; // 重置無盡模式
        bullets.clear();
        enemies.clear();
        healthPacks.clear();
    }
    
    // 進入無盡模式
    public void enterEndlessMode() {
        isGameWon = false;
        isEndlessMode = true;
        currentLevel = 6;
        endlessScore = 0;
        player.hp = 100; // 給予滿血開始
        bullets.clear();
        enemies.clear();
        healthPacks.clear();
    }
    
    public void levelUp() {
        currentLevel++;
        if (currentLevel > 5 && !isEndlessMode) {
            isGameWon = true; 
        } else {
            score = 0; 
            player.hp = 100; 
            player.x = Main.WIDTH / 2.0; 
            player.y = Main.HEIGHT / 2.0;
            bullets.clear();
            enemies.clear(); 
            healthPacks.clear();
        }
    }

    // 統一處理加分與無盡模式升級邏輯
    public void addScore(int points) {
        if (isEndlessMode) {
            endlessScore += points;
            // 無盡模式每 300 分升一級，並微幅補血
            if (endlessScore >= (currentLevel - 5) * 300) {
                currentLevel++;
                player.hp = Math.min(100, player.hp + 30); 
            }
        } else {
            score += points;
        }
    }

    public void useNovaSkill() {
        if (player.tryUseNova()) {
            for (int i = enemies.size() - 1; i >= 0; i--) {
                Enemy e = enemies.get(i);
                if (distance(player.x, player.y, e.x, e.y) < 200) {
                    enemies.remove(i);
                    addScore(10); // 改用加分方法
                    
                    if (Math.random() < 0.20) {
                        healthPacks.add(new HealthPack(e.x, e.y));
                    }
                }
            }
        }
    }

    public void updateGame() {
        if (gameOver || isGameWon) return;

        // 一般模式過關判定
        if (!isEndlessMode && score >= 200) {
            levelUp();
            return;
        }

        for (int i = healthPacks.size() - 1; i >= 0; i--) {
            HealthPack hpPack = healthPacks.get(i);
            if (distance(player.x, player.y, hpPack.x, hpPack.y) < 25) {
                player.hp = Math.min(100, player.hp + hpPack.healAmount);
                healthPacks.remove(i);
            }
        }

        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            b.update();
            if (b.isOffScreen()) bullets.remove(i);
        }

        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy e = enemies.get(i);
            e.update(player);

            if (distance(e.x, e.y, player.x, player.y) < 20) {
                player.hp -= 10;
                enemies.remove(i);
                if (player.hp <= 0) gameOver = true;
                continue;
            }

            for (int j = bullets.size() - 1; j >= 0; j--) {
                Bullet b = bullets.get(j);
                if (distance(e.x, e.y, b.x, b.y) < 15) {
                    e.hp -= b.damage;
                    bullets.remove(j);
                    if (e.hp <= 0) {
                        enemies.remove(i);
                        addScore(10); // 改用加分方法
                        
                        if (Math.random() < 0.20) {
                            healthPacks.add(new HealthPack(e.x, e.y));
                        }
                        break;
                    }
                }
            }
        }
    }

    private double distance(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }
    
    public Weapon getCurrentWeapon() {
        return weapons[currentWeaponIndex];
    }
}

// 遊戲畫布與輸入處理
class GamePanel extends JPanel implements ActionListener, KeyListener, MouseListener, MouseMotionListener {
    private GameManager gm = new GameManager();
    private Timer timer;
    
    private boolean up, down, left, right, isShooting, isSprinting;
    private int mouseX, mouseY;
    private long lastShootTime = 0;

    public GamePanel() {
        this.setBackground(Color.DARK_GRAY);
        this.setFocusable(true);
        this.addKeyListener(this);
        this.addMouseListener(this);
        this.addMouseMotionListener(this);
        
        timer = new Timer(16, this);
        timer.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!gm.gameOver && !gm.isGameWon) {
            gm.player.move(up, down, left, right, isSprinting);
            
            if (isShooting) {
                long currentTime = System.currentTimeMillis();
                Weapon currentWpn = gm.getCurrentWeapon();
                if (currentTime - lastShootTime >= currentWpn.fireCooldown) {
                    gm.bullets.add(new Bullet(gm.player.x, gm.player.y, mouseX, mouseY, currentWpn.damage));
                    lastShootTime = currentTime;
                }
            }

            // 無盡模式下，生成率會一直上升，最多設定在每次迴圈 15% 機率，避免畫面塞爆卡頓
            double spawnRate = Math.min(0.15, 0.02 + (gm.currentLevel * 0.015));
            if (Math.random() < spawnRate) {
                double spawnX = Math.random() > 0.5 ? -20 : Main.WIDTH + 20; 
                double spawnY = Math.random() * Main.HEIGHT;
                gm.enemies.add(new Enemy(spawnX, spawnY, gm.currentLevel));
            }

            gm.updateGame();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); 
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        long timeSinceNova = System.currentTimeMillis() - gm.player.lastNovaTime;
        if (timeSinceNova < 300) {
            int alpha = (int) (255 * (1.0 - timeSinceNova / 300.0));
            g2d.setColor(new Color(0, 255, 255, Math.max(0, alpha)));
            g2d.fillOval((int)gm.player.x - 200, (int)gm.player.y - 200, 400, 400); 
        }

        if (gm.isGameWon) {
            g2d.setColor(Color.YELLOW);
            g2d.setFont(new Font("Arial", Font.BOLD, 100));
            g2d.drawString("YOU WIN!", Main.WIDTH / 2 - 250, Main.HEIGHT / 2 - 50);
            
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("微軟正黑體", Font.BOLD, 24));
            g2d.drawString("- 按 Y 鍵進入無盡模式 -", Main.WIDTH / 2 - 130, Main.HEIGHT / 2 + 10);
            g2d.drawString("- 按 R 鍵重新開始 -", Main.WIDTH / 2 - 110, Main.HEIGHT / 2 + 50);
            return;
        }

        if (gm.gameOver) {
            g2d.setColor(Color.RED);
            g2d.setFont(new Font("Arial", Font.BOLD, 80));
            g2d.drawString("GAME OVER", Main.WIDTH / 2 - 250, Main.HEIGHT / 2 - 50);
            
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("微軟正黑體", Font.BOLD, 24));
            // 若死在無盡模式，顯示總分數
            if (gm.isEndlessMode) {
                g2d.drawString("無盡模式總分: " + gm.endlessScore, Main.WIDTH / 2 - 140, Main.HEIGHT / 2 + 10);
                g2d.drawString("- 按 R 鍵重新開始 -", Main.WIDTH / 2 - 110, Main.HEIGHT / 2 + 50);
            } else {
                g2d.drawString("- 按 R 鍵重新開始 -", Main.WIDTH / 2 - 110, Main.HEIGHT / 2 + 10);
            }
            return;
        }

        for (HealthPack hp : gm.healthPacks) hp.draw(g2d);
        for (Enemy e : gm.enemies) e.draw(g2d);
        for (Bullet b : gm.bullets) b.draw(g2d);
        gm.player.draw(g2d);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("微軟正黑體", Font.BOLD, 20));
        
        // 依據模式切換文字顯示
        if (gm.isEndlessMode) {
            g2d.drawString("關卡: " + gm.currentLevel + " (無盡)", 20, 40);
            g2d.drawString("血量: " + gm.player.hp, 20, 70);
            g2d.drawString("無盡分數: " + gm.endlessScore, 20, 100);
        } else {
            g2d.drawString("關卡: " + gm.currentLevel + " / 5", 20, 40);
            g2d.drawString("血量: " + gm.player.hp, 20, 70);
            g2d.drawString("進度: " + gm.score + " / 200", 20, 100);
        }
        g2d.drawString("武器: " + gm.getCurrentWeapon().name, 20, 130);
        
        int uiY = Main.HEIGHT - 100;
        drawSkillSlot(g2d, "衝刺 Dash", "[ SPACE ]", 20, uiY, timeSinceNova, gm.player.lastDashTime, gm.player.DASH_COOLDOWN);
        drawSkillSlot(g2d, "掃蕩 Nova", "[ E 鍵 ]", 140, uiY, timeSinceNova, gm.player.lastNovaTime, gm.player.NOVA_COOLDOWN);
        
        g2d.setColor(Color.GRAY);
        g2d.setFont(new Font("微軟正黑體", Font.BOLD, 14));
        g2d.drawString("按 ESC 鍵離開遊戲", Main.WIDTH - 150, 30);
    }
    
    private void drawSkillSlot(Graphics2D g2d, String name, String keyText, int x, int y, long currentTime, long lastUseTime, long cooldown) {
        int width = 100;
        int height = 60;
        
        g2d.setColor(new Color(40, 40, 40, 200));
        g2d.fillRect(x, y, width, height);
        g2d.setColor(Color.LIGHT_GRAY);
        g2d.drawRect(x, y, width, height);

        g2d.setColor(Color.WHITE);
        g2d.setFont(new Font("微軟正黑體", Font.BOLD, 12));
        g2d.drawString(name, x + 10, y + 25);
        g2d.setColor(Color.YELLOW);
        g2d.setFont(new Font("Arial", Font.BOLD, 12));
        g2d.drawString(keyText, x + 25, y + 48);

        long timePassed = System.currentTimeMillis() - lastUseTime;
        if (timePassed < cooldown) {
            long timeLeft = cooldown - timePassed;
            double percentLeft = (double) timeLeft / cooldown;
            int maskHeight = (int) (height * percentLeft);

            g2d.setColor(new Color(0, 0, 0, 160));
            g2d.fillRect(x, y + (height - maskHeight), width, maskHeight);

            g2d.setColor(Color.ORANGE);
            g2d.setFont(new Font("Arial", Font.BOLD, 16));
            g2d.drawString(String.format("%.1f s", timeLeft / 1000.0), x + 25, y - 5);
        } else {
            g2d.setColor(Color.GREEN);
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.drawString("READY", x + 25, y - 5);
        }
    }

    @Override public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();
        
        if (key == KeyEvent.VK_ESCAPE) {
            System.exit(0);
        }
        
        // 勝利時按 Y 進入無盡模式
        if (key == KeyEvent.VK_Y && gm.isGameWon) {
            gm.enterEndlessMode();
        }
        
        // 死亡或勝利時按 R 重新開始遊戲 (回到第 1 關)
        if (key == KeyEvent.VK_R && (gm.gameOver || gm.isGameWon)) {
            gm.restartGame();
        }
        
        if (!gm.gameOver && !gm.isGameWon) {
            if (key == KeyEvent.VK_W) up = true;
            if (key == KeyEvent.VK_S) down = true;
            if (key == KeyEvent.VK_A) left = true;
            if (key == KeyEvent.VK_D) right = true;
            
            if (key == KeyEvent.VK_SHIFT) isSprinting = true;
            if (key == KeyEvent.VK_SPACE) gm.player.dash(up, down, left, right);
            if (key == KeyEvent.VK_E) gm.useNovaSkill();
            
            if (key == KeyEvent.VK_1) gm.currentWeaponIndex = 0;
            if (key == KeyEvent.VK_2) gm.currentWeaponIndex = 1;
            if (key == KeyEvent.VK_3) gm.currentWeaponIndex = 2;
        }
    }

    @Override public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();
        if (key == KeyEvent.VK_W) up = false;
        if (key == KeyEvent.VK_S) down = false;
        if (key == KeyEvent.VK_A) left = false;
        if (key == KeyEvent.VK_D) right = false;
        
        if (key == KeyEvent.VK_SHIFT) isSprinting = false; 
    }

    @Override public void mousePressed(MouseEvent e) { if(e.getButton() == MouseEvent.BUTTON1) isShooting = true; }
    @Override public void mouseReleased(MouseEvent e) { if(e.getButton() == MouseEvent.BUTTON1) isShooting = false; }
    @Override public void mouseMoved(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
    @Override public void mouseDragged(MouseEvent e) { mouseX = e.getX(); mouseY = e.getY(); }
    
    @Override public void keyTyped(KeyEvent e) {}
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}