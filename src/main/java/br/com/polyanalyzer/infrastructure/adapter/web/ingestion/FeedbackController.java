package br.com.polyanalyzer.infrastructure.adapter.web.ingestion;

import br.com.polyanalyzer.domain.service.FeedbackRegistration;
import br.com.polyanalyzer.infrastructure.adapter.web.ingestion.dto.FeedbackRequest;
import br.com.polyanalyzer.infrastructure.adapter.web.ingestion.dto.FeedbackResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/feedbacks")
public class FeedbackController {

    private final FeedbackRegistration feedbackRegistration;

    public FeedbackController(FeedbackRegistration feedbackRegistration) {
        this.feedbackRegistration = feedbackRegistration;
    }

    @PostMapping
    @Transactional
    public ResponseEntity<FeedbackResponse> create(@Valid @RequestBody FeedbackRequest request) {
        UUID id = feedbackRegistration.register(request.comment());
        return ResponseEntity.created(URI.create("/feedbacks/" + id)).body(new FeedbackResponse(id));
    }
}
