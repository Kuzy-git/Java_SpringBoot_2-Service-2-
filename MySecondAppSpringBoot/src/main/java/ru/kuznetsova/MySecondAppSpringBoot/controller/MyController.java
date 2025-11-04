package ru.kuznetsova.MySecondAppSpringBoot.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.kuznetsova.MySecondAppSpringBoot.exception.UnsupportedCodeException;
import ru.kuznetsova.MySecondAppSpringBoot.exception.ValidationFailedException;
import ru.kuznetsova.MySecondAppSpringBoot.model.*;
import ru.kuznetsova.MySecondAppSpringBoot.service.ModifyResponseService;
import ru.kuznetsova.MySecondAppSpringBoot.service.ValidationService;
import ru.kuznetsova.MySecondAppSpringBoot.util.DateTimeUtil;

import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

@Slf4j
@RestController
public class MyController {

    private final ValidationService validationService;

    private final ModifyResponseService modifyResponseService;

    @Autowired
    public MyController(ValidationService validationService,
                        @Qualifier("ModifySystemTimeResponseService") ModifyResponseService modifyResponseService) {
        this.validationService = validationService;
        this.modifyResponseService = modifyResponseService;
    }

    @PostMapping(value = "/feedback")
    public ResponseEntity<Response> feedback(@Valid @RequestBody Request request, BindingResult bindingResult) {

        log.info("Получен запрос: {}", request);

        try {
            validationService.isValid(bindingResult);

            // Вычисление задержки
            try {
                Instant sentTime = Instant.parse(request.getSystemTime());
                Instant receivedTime = Instant.now();
                Duration duration = Duration.between(sentTime, receivedTime);
                log.info("Задержка от отправки Service 1 до получения Service 2: {} мс", duration.toMillis());
            } catch (Exception e) {
                log.warn("Не удалось вычислить разницу во времени: {}", e.getMessage());
            }

        } catch (Exception e) {
            log.error("Ошибка валидации запроса: {}", e.getMessage());
        }

        Response response = Response.builder()
                .uid(request.getUid())
                .operationUid(request.getOperationUid())
                .systemTime(DateTimeUtil.getCustomFormat().format(new Date()))
                .code(Codes.SUCCESS)
                .errorCode(ErrorCodes.EMPTY)
                .errorMessage(ErrorMessage.EMPTY)
                .build();

        log.info("Содан базовый response: {}", request);

        try {
            // Проверка ошибок валидации
            if (bindingResult.hasErrors()) {
                log.error("Ошибки валидации: {}", bindingResult.getAllErrors());
            }

            validationService.isValid(bindingResult);
            log.info("Валидация прошла успешно для запроса с uid: {}", request.getUid());

        } catch (ValidationFailedException e) {
            log.error("Ошибки валидации запроса: {}", e.getMessage());
            response.setCode(Codes.FAILED);
            response.setErrorCode(ErrorCodes.VALIDATION_EXCEPTION);
            response.setErrorMessage(ErrorMessage.VALIDATION);
            log.info("Response после обработки ошибки валидации: {}", response);
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);

        } catch (UnsupportedCodeException e) {
            log.error("Ошибка: неподдерживаемый код — {}", e.getMessage());
            response.setCode(Codes.FAILED);
            response.setErrorCode(ErrorCodes.UNSUPPORTED_EXCEPTION);
            response.setErrorMessage(ErrorMessage.UNSUPPORTED);
            log.info("Response после UnsupportedCodeException: {}", response);
            return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);

        } catch (Exception e) {
            log.error("Неизвестная ошибка: {}", e.getMessage(), e);
            response.setCode(Codes.FAILED);
            response.setErrorCode(ErrorCodes.UNKNOWN_EXCEPTION);
            response.setErrorMessage(ErrorMessage.UNKNOWN);
            return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
        }
        // Модификация ответа
        Response modifiedResponse = modifyResponseService.modify(response);
        log.info("Response после модификации: {}", modifiedResponse);

        return new ResponseEntity<>(modifiedResponse, HttpStatus.OK);
    }
}
