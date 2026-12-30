package game;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.Executors;

/** Same-origin web interface. The Java engine is the sole authority for moves and scores. */
public final class WebServer {
    private static final int MAX_SESSIONS=1000;
    private static final long IDLE_MILLIS=3_600_000;
    private static final Map<String,Session> sessions=new LinkedHashMap<>(16,.75f,true);
    private static final boolean secureCookie=Boolean.parseBoolean(System.getenv("SECURE_COOKIE"));
    private static final class Session {
        final Match match=new Match();
        long seen=System.currentTimeMillis();
        long revision=0;
    }

    public static void main(String[] args) throws IOException {
        int port=Integer.parseInt(System.getenv().getOrDefault("PORT","8080"));
        String host=System.getenv().getOrDefault("HOST","127.0.0.1");
        HttpServer server=HttpServer.create(new InetSocketAddress(host,port),64);
        server.createContext("/",WebServer::handle);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Noughts & Crosses — http://"+host+":"+server.getAddress().getPort());
    }

    private static void handle(HttpExchange ex) throws IOException {
        try {
            ex.getResponseHeaders().set("X-Content-Type-Options","nosniff");
            ex.getResponseHeaders().set("X-Frame-Options","DENY");
            ex.getResponseHeaders().set("Referrer-Policy","no-referrer");
            ex.getResponseHeaders().set("Content-Security-Policy","default-src 'self'; object-src 'none'; frame-ancestors 'none'; base-uri 'none'");
            ex.getResponseHeaders().set("Cache-Control","no-store");
            String path=ex.getRequestURI().getPath();
            String method=ex.getRequestMethod();
            if(path.equals("/health") && method.equals("GET")) { json(ex,200,"{\"status\":\"ok\"}"); return; }
            if(path.startsWith("/api/")) { api(ex,path,method); return; }
            if(!method.equals("GET")) { json(ex,405,error("Method not allowed.")); return; }
            String resource=switch(path) {
                case "/", "/index.html" -> "/web/index.html";
                case "/style.css" -> "/web/style.css";
                case "/app.js" -> "/web/app.js";
                case "/favicon.svg" -> "/web/favicon.svg";
                default -> null;
            };
            if(resource==null) { json(ex,404,error("Not found.")); return; }
            try(var stream=WebServer.class.getResourceAsStream(resource)) {
                if(stream==null) { json(ex,500,error("Missing resource.")); return; }
                String type=resource.endsWith(".css")?"text/css":resource.endsWith(".js")?"text/javascript":
                        resource.endsWith(".svg")?"image/svg+xml":"text/html";
                send(ex,200,type+"; charset=utf-8",stream.readAllBytes());
            }
        } catch(IllegalArgumentException e) { json(ex,400,error(e.getMessage())); }
        catch(Exception e) {
            System.err.println("Request failed: "+e.getClass().getSimpleName());
            json(ex,500,error("Something went wrong. Please try again."));
        } finally { ex.close(); }
    }

    private static synchronized Session session(HttpExchange ex) {
        long now=System.currentTimeMillis();
        sessions.entrySet().removeIf(entry -> now-entry.getValue().seen>IDLE_MILLIS);
        String id=null;
        String cookie=ex.getRequestHeaders().getFirst("Cookie");
        if(cookie!=null) for(String part:cookie.split(";")) {
            String[] pair=part.trim().split("=",2);
            if(pair.length==2 && pair[0].equals("nc_session")) id=pair[1];
        }
        Session session=id==null?null:sessions.get(id);
        if(session==null) {
            while(sessions.size()>=MAX_SESSIONS) sessions.remove(sessions.keySet().iterator().next());
            id=UUID.randomUUID().toString();
            session=new Session();
            sessions.put(id,session);
            ex.getResponseHeaders().add("Set-Cookie","nc_session="+id+"; Path=/; HttpOnly; SameSite=Strict"+(secureCookie?"; Secure":""));
        }
        session.seen=now;
        return session;
    }

    private static void api(HttpExchange ex,String path,String method) throws IOException {
        if(path.equals("/api/state") && method.equals("GET")) {
            Session s=session(ex); synchronized(s) { json(ex,200,state(s)); } return;
        }
        if(!Set.of("/api/configure","/api/move","/api/rematch","/api/restart").contains(path)) {
            json(ex,404,error("Unknown endpoint.")); return;
        }
        if(!method.equals("POST")) { json(ex,405,error("Method not allowed.")); return; }
        // A custom header is not permitted in a cross-origin simple request. No CORS is enabled.
        if(!"1".equals(ex.getRequestHeaders().getFirst("X-Game-Request"))) {
            json(ex,403,error("Use the same-origin game client.")); return;
        }
        String contentType=ex.getRequestHeaders().getFirst("Content-Type");
        if(contentType==null || !contentType.startsWith("application/x-www-form-urlencoded")) {
            json(ex,415,error("Expected form data.")); return;
        }
        byte[] data=ex.getRequestBody().readNBytes(4097);
        if(data.length>4096) { json(ex,413,error("Request is too large.")); return; }
        Map<String,String> form=parse(new String(data,StandardCharsets.UTF_8));
        Session s=session(ex);
        synchronized(s) {
            if(!Long.toString(s.revision).equals(form.get("revision"))) {
                json(ex,409,error("The game has changed. Refreshing the board.")); return;
            }
            switch(path) {
                case "/api/configure" -> {
                    String mark=form.getOrDefault("humanMark","X");
                    if(mark.length()!=1) throw new IllegalArgumentException("Invalid mark.");
                    s.match.configure(Match.Mode.valueOf(form.getOrDefault("mode","LOCAL")),
                        ComputerPlayer.Difficulty.valueOf(form.getOrDefault("difficulty","HARD")),mark.charAt(0),
                        form.getOrDefault("xName","Player One"),form.getOrDefault("oName","Player Two"));
                }
                case "/api/move" -> {
                    int row=Integer.parseInt(form.getOrDefault("row","-1"));
                    int col=Integer.parseInt(form.getOrDefault("col","-1"));
                    var result=s.match.move(row,col);
                    if(result!=Board.MoveResult.SUCCESS) {
                        json(ex,409,error("Move rejected: "+result)); return;
                    }
                }
                case "/api/rematch" -> {
                    if(!s.match.board().isFinished()) { json(ex,409,error("Finish the round first, or restart it.")); return; }
                    s.match.rematch();
                }
                case "/api/restart" -> {
                    if(s.match.board().isFinished()) { json(ex,409,error("The round ended. Start a rematch.")); return; }
                    s.match.restart();
                }
            }
            s.revision++;
            json(ex,200,state(s));
        }
    }

    private static Map<String,String> parse(String data) {
        Map<String,String> values=new HashMap<>();
        if(!data.isEmpty()) for(String pair:data.split("&")) {
            String[] parts=pair.split("=",2);
            String key=URLDecoder.decode(parts[0],StandardCharsets.UTF_8);
            String value=parts.length==2?URLDecoder.decode(parts[1],StandardCharsets.UTF_8):"";
            if(values.putIfAbsent(key,value)!=null) throw new IllegalArgumentException("Duplicate form field.");
        }
        return values;
    }

    private static String state(Session s) {
        Match m=s.match;
        Board b=m.board();
        StringJoiner cells=new StringJoiner(",","[","]");
        for(int i=0;i<3;i++) for(int j=0;j<3;j++) cells.add(b.getCell(i,j)==null?"null":quote(""+b.getCell(i,j).getMark()));
        StringJoiner winning=new StringJoiner(",","[","]");
        for(Board.Cell c:b.getWinningLine()) winning.add(""+(c.row()*3+c.col()));
        Player winner=b.getWinner();
        String status=winner!=null?"WIN":b.isFull()?"DRAW":"PLAYING";
        return "{\"board\":"+cells+",\"winning\":"+winning+",\"turn\":"+quote(""+b.getNextPlayer().getMark())
             +",\"winner\":"+(winner==null?"null":quote(""+winner.getMark()))+",\"status\":"+quote(status)
             +",\"mode\":"+quote(m.mode().name())+",\"difficulty\":"+quote(m.difficulty().name())
             +",\"humanMark\":"+quote(""+m.humanMark())+",\"xName\":"+quote(m.x().getName())+",\"oName\":"+quote(m.o().getName())
             +",\"xWins\":"+m.xWins()+",\"oWins\":"+m.oWins()+",\"draws\":"+m.draws()+",\"moves\":"+b.getMoves()
             +",\"round\":"+m.round()+",\"revision\":"+s.revision+"}";
    }

    private static String quote(String v) {
        StringBuilder out=new StringBuilder("\"");
        for(char c:v.toCharArray()) switch(c) {
            case '"' -> out.append("\\\""); case '\\' -> out.append("\\\\");
            default -> { if(c<32) out.append(String.format("\\u%04x",(int)c)); else out.append(c); }
        }
        return out.append('"').toString();
    }
    private static String error(String message) { return "{\"error\":"+quote(message==null?"Invalid request.":message)+"}"; }
    private static void json(HttpExchange ex,int status,String body) throws IOException {
        send(ex,status,"application/json; charset=utf-8",body.getBytes(StandardCharsets.UTF_8));
    }
    private static void send(HttpExchange ex,int status,String contentType,byte[] data) throws IOException {
        ex.getResponseHeaders().set("Content-Type",contentType);
        ex.sendResponseHeaders(status,data.length);
        try(var output=ex.getResponseBody()) { output.write(data); }
    }
}
