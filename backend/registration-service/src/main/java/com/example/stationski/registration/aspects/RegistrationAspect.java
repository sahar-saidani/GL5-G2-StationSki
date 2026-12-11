package com.example.stationski.registration.aspects;

import com.example.stationski.common.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/** Spring AOP (cf. étude de cas TP2, question G). */
@Slf4j
@Aspect
@Component
public class RegistrationAspect {

    /** Message dédié quand une inscription échoue parce que le créneau n'a plus de place. */
    @AfterThrowing(pointcut = "execution(* com.example.stationski.registration.services.IRegistrationServices.registerSlot(..))",
            throwing = "ex")
    public void onRegistrationFailure(JoinPoint joinPoint, Throwable ex) {
        if (ex instanceof BusinessException && ex.getMessage() != null && ex.getMessage().contains("Capacité")) {
            log.warn("Le nombre de places demandées dépasse le nombre de places restantes du créneau (args={})",
                    joinPoint.getArgs());
        } else {
            log.warn("Inscription refusée : {}", ex.getMessage());
        }
    }

    /** Mesure et journalise la durée de chaque opération du service d'inscription. */
    @Around("execution(* com.example.stationski.registration.services.IRegistrationServices.*(..))")
    public Object time(ProceedingJoinPoint pjp) throws Throwable {
        long start = System.nanoTime();
        try {
            return pjp.proceed();
        } finally {
            log.debug("{} exécuté en {} ms", pjp.getSignature().getName(), (System.nanoTime() - start) / 1_000_000);
        }
    }
}
