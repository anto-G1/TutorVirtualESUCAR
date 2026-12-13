package cl.esucar;

import java.net.URI;
import java.net.http.*;
import java.net.http.HttpRequest;
import java.time.*;
import java.util.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.*;

@SpringBootApplication
@RestController
public class CalendarService {
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(CalendarService.class);
        app.setDefaultProperties(Map.of("server.address","127.0.0.1","server.port","8091"));
        app.run(args);
    }
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private final ObjectMapper json = new ObjectMapper();
    static final String PATH = "/rest/v1/institutional_calendar_events";

    record Event(String title, LocalDate starts_on, LocalDate ends_on, String note) {
        Map<String,Object> fields(boolean create) {
            if (title==null || title.isBlank() || title.strip().length()>120 || starts_on==null ||
                ends_on==null || ends_on.isBefore(starts_on) || (note!=null && note.strip().length()>500))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Revisa el evento");
            Map<String,Object> result = new HashMap<>();
            result.put("title",title.strip());
            result.put("starts_on",starts_on.toString());
            result.put("ends_on",ends_on.toString());
            result.put("academic_year",starts_on.getYear());
            result.put("note",note==null ? "" : note.strip());
            if(create) result.put("source_document","Gestión ESUCAR");
            return result;
        }
    }
    @GetMapping("/estado")
    public Map<String,String> status() { return Map.of("servicio","calendario"); }

    @RequestMapping(path=PATH,method={RequestMethod.GET,RequestMethod.POST,RequestMethod.PATCH,RequestMethod.PUT,RequestMethod.DELETE})
    public ResponseEntity<byte[]> events(HttpMethod method, @RequestHeader("Authorization") String token,
            @RequestParam(required=false) String id, @RequestBody(required=false) Event event) throws Exception {
        if(!token.startsWith("Bearer ") || token.length()<8) return ResponseEntity.status(401).build();
        String root=System.getenv("SUPABASE_URL"), key=System.getenv("SUPABASE_PUBLISHABLE_KEY");
        if(root==null || !root.startsWith("https://") || key==null) return ResponseEntity.status(503).build();
        String verb=method==HttpMethod.PUT ? "PATCH" : method.name();
        String query="";
        if(verb.equals("GET")) query="?select=id,title,starts_on,ends_on,source_document,note,academic_year&order=starts_on.asc";
        if(verb.equals("PATCH") || verb.equals("DELETE")) {
            if(id==null || !id.matches("eq[.][1-9][0-9]*")) return ResponseEntity.badRequest().build();
            query="?id="+id;
        }
        var body=HttpRequest.BodyPublishers.noBody();
        if(verb.equals("POST") || verb.equals("PATCH")) {
            if(event==null) return ResponseEntity.badRequest().build();
            body=HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(event.fields(verb.equals("POST"))));
        }
        var request=HttpRequest.newBuilder(URI.create(root.replaceAll("/+$","")+PATH+query))
            .timeout(Duration.ofSeconds(12)).header("apikey",key).header("Authorization",token)
            .header("Content-Type","application/json").header("Prefer","return=representation")
            .method(verb,body).build();
        var response=client.send(request,HttpResponse.BodyHandlers.ofByteArray());
        return ResponseEntity.status(response.statusCode()).contentType(MediaType.APPLICATION_JSON).body(response.body());
    }
}
