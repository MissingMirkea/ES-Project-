package ro.foodwise.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;
import ro.foodwise.service.CatalogSocketServer;
import java.io.IOException;
import java.util.Map;

@RestController
public class SocketCatalogController {
    private final CatalogSocketServer server;
    private final ObjectMapper json;
    public SocketCatalogController(CatalogSocketServer server, ObjectMapper json) {
        this.server = server; this.json = json;
    }
    @GetMapping("/api/demo/catalog-socket")
    public Map<String,Object> catalogue() throws IOException {
        return Map.of("transport", "TCP", "port", server.port(), "execution", "one virtual thread per client",
                "catalogue", json.readTree(server.requestProducts()));
    }
}
