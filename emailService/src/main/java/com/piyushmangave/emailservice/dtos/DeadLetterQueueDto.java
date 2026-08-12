package com.piyushmangave.emailservice.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DeadLetterQueueDto {
    private String originalMessage;
    private String error;
    private Long timestamp;
    private Integer retryCount;
}
