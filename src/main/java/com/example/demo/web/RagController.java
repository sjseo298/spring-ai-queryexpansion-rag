package com.example.demo.web;

import com.example.demo.rag.IngestionService;
import com.example.demo.rag.RagService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RagController {

    private final IngestionService ingestionService;
    private final RagService ragService;

    public RagController(IngestionService ingestionService, RagService ragService) {
        this.ingestionService = ingestionService;
        this.ragService = ragService;
    }

    @PostMapping("/ingest")
    public String ingest() {
        ingestionService.ingest();
        return "Ingestion completed successfully.";
    }

    @GetMapping("/rag")
    public String ask(@RequestParam("question") String query) {
        return ragService.retrieveAndGenerate(query);
    }
}
