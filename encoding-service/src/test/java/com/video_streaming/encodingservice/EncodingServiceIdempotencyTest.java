package com.video_streaming.encodingservice;

import com.video_streaming.encodingservice.event.VideoEncodedEvent;
import com.video_streaming.encodingservice.event.VideoUploadedEvent;
import com.video_streaming.encodingservice.service.EncodingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.nio.file.Path;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EncodingServiceIdempotencyTest {

    @Mock S3Client s3Client;
    @Mock KafkaTemplate<String, VideoEncodedEvent> kafkaTemplate;
    @InjectMocks EncodingService encodingService;

    @Test
    void duplicateEventRepublishesResultWithoutReEncoding() {
        when(s3Client.headObject(any(HeadObjectRequest.class)))
                .thenReturn(HeadObjectResponse.builder().build());
        VideoUploadedEvent event = new VideoUploadedEvent();
        event.setMovieId("abc-123");
        event.setVideoKey("raw/abc-123/x.mp4");

        encodingService.encodeVideo(event);

        verify(kafkaTemplate).send(eq("video.encoded"), eq("abc-123"),
                any(VideoEncodedEvent.class));
        verify(s3Client, never()).getObject(any(GetObjectRequest.class), any(Path.class));
    }
}