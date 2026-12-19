package designpatterns.structural.proxy.modern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marca métodos que o proxy dinâmico deve auditar. É o mecanismo por trás de @Transactional e @Cacheable. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Audited {
}
