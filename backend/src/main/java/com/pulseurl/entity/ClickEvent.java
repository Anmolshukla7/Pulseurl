package com.pulseurl.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "click_events", indexes = {
        @Index(name = "idx_click_events_url_date", columnList = "short_url_id, clickDate"),
        @Index(name = "idx_click_events_clicked_at", columnList = "clickedAt")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClickEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "short_url_id", nullable = false)
    private ShortUrl shortUrl;

    @Column(nullable = false, length = 60)
    private String browser;

    @Column(nullable = false, length = 60)
    private String os;

    @Column(nullable = false, length = 30)
    private String deviceType;

    @Column(nullable = false, length = 255)
    private String referer;

    @Column(length = 64)
    private String ipAddress;

    @Column(nullable = false)
    private LocalDate clickDate;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private Instant clickedAt = Instant.now();
}
