package com.video_streaming.encodingservice.config;

import com.video_streaming.encodingservice.event.VideoUploadedEvent;
import com.video_streaming.encodingservice.service.EncodingService;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerRecordRecoverer;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaErrorHandlingConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<?, ?> template,
                                                 EncodingService encodingService) {
        DeadLetterPublishingRecoverer toDlt = new DeadLetterPublishingRecoverer(template);

        ConsumerRecordRecoverer recoverer = (record, ex) -> {
            toDlt.accept(record, ex);   // park the event in video.uploaded-dlt
            if (record.value() instanceof VideoUploadedEvent event) {
                encodingService.publishFailure(event.getMovieId(), ex.getMessage());
            }
        };

        // 3 retries, 5 seconds apart, then dead-letter
        return new DefaultErrorHandler(recoverer, new FixedBackOff(5000L, 3L));
    }

    // Same partition count as video.uploaded, so dead-lettering can't fail
    @Bean
    public NewTopic videoUploadedDlt() {
        return TopicBuilder.name("video.uploaded-dlt").partitions(3).replicas(1).build();
    }
}