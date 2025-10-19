package ru.kuznetsova.MySecondAppSpringBoot.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder

public class Response {

    private String uid;
    private String operationUid;
    private String systemTime;
    private Codes code;
    private ErrorCodes errorCode;
    private ErrorMessage errorMessage;

}
