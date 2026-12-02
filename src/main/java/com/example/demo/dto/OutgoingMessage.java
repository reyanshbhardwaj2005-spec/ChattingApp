package com.example.demo.dto;

import lombok.*;
import java.time.Instant;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Data
public class OutgoingMessage {

    public Long id;
    public String from;
    public String to;
    public String content;
    public Instant timestamp;
}
