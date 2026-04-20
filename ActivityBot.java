import net.dv8tion.jda.api.*;
import net.dv8tion.jda.api.entities.*;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import javax.security.auth.login.LoginException;
import java.io.*;
import java.time.*;
import java.util.*;

public class ActivityBot extends ListenerAdapter {

    private static final String TOKEN = "TOKEN"; // your bot token
    private static final long GUILD_ID = 1453298243575353428L; // your server ID
    private static final int INACTIVE_DAYS = 14; // days of inactivity

    private static final File DATA_FILE = new File("activity.txt");
    private static final Map<Long, Instant> lastMessage = new HashMap<>();
    private static JDA jda;

    public static void main(String[] args) throws LoginException, InterruptedException {
        loadData();

        jda = JDABuilder.createDefault(TOKEN)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MEMBERS)
                .addEventListeners(new ActivityBot())
                .build()
                .awaitReady();

        startChecker();
        System.out.println("Bot is running!");
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;

        long userId = event.getAuthor().getIdLong();
        lastMessage.put(userId, Instant.now());
        saveData();
    }

    private static void startChecker() {
        Timer timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                Guild guild = jda.getGuildById(GUILD_ID);
                if (guild == null) return;

                Instant now = Instant.now();
                for (Member member : guild.getMembers()) {
                    if (member.getUser().isBot()) continue;

                    Instant last = lastMessage.get(member.getIdLong());
                    if (last == null) continue;

                    long days = Duration.between(last, now).toDays();
                    if (days >= INACTIVE_DAYS) {
                        try {
                            // remove all roles
                            guild.modifyMemberRoles(member, new ArrayList<>()).queue();
                            System.out.println("Removed roles from " + member.getUser().getName());
                        } catch (Exception e) {
                            System.out.println("Failed to remove roles for " + member.getUser().getName());
                        }
                    }
                }
            }
        }, 0, 1000L * 60 * 60 * 24); // check every 24 hours
    }

    private static void saveData() {
        try (PrintWriter pw = new PrintWriter(DATA_FILE)) {
            for (Map.Entry<Long, Instant> entry : lastMessage.entrySet()) {
                pw.println(entry.getKey() + "," + entry.getValue().toString());
            }
        } catch (Exception ignored) {}
    }

    private static void loadData() {
        if (!DATA_FILE.exists()) return;

        try (Scanner sc = new Scanner(DATA_FILE)) {
            while (sc.hasNextLine()) {
                String[] parts = sc.nextLine().split(",");
                long id = Long.parseLong(parts[0]);
                Instant time = Instant.parse(parts[1]);
                lastMessage.put(id, time);
            }
        } catch (Exception ignored) {}
    }
}