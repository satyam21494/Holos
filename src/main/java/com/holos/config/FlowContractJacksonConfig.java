package com.holos.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.DeserializationProblemHandler;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.holos.agent.FlowEdge;
import com.holos.agent.FlowGraph;
import com.holos.agent.FlowNode;
import java.io.IOException;
import java.util.Set;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Makes the conversation-flow graph contract strict. Spring Boot turns off
 * {@code FAIL_ON_UNKNOWN_PROPERTIES} globally, which is the right default for most request bodies
 * and exactly wrong for an authored graph: a node setting the runtime does not execute (an
 * expression, a retry count, a knowledge source) would be accepted, reported as saved, and never
 * run. {@code @JsonIgnoreProperties(ignoreUnknown = false)} cannot undo a mapper-wide opt-out, so
 * the three contract records get a problem handler that refuses unknown properties for them alone.
 * Every other type keeps the lenient mapper behaviour.
 */
@Configuration
public class FlowContractJacksonConfig {

    private static final Set<Class<?>> STRICT_TYPES = Set.of(FlowGraph.class, FlowNode.class, FlowEdge.class);

    @Bean
    Jackson2ObjectMapperBuilderCustomizer strictFlowContract() {
        return builder -> builder.postConfigurer(mapper ->
                mapper.addHandler(new DeserializationProblemHandler() {
                    @Override
                    public boolean handleUnknownProperty(
                            DeserializationContext context, JsonParser parser, JsonDeserializer<?> deserializer,
                            Object beanOrClass, String propertyName
                    ) throws IOException {
                        Class<?> type = beanOrClass instanceof Class<?> c ? c : beanOrClass.getClass();
                        if (STRICT_TYPES.contains(type)) {
                            throw UnrecognizedPropertyException.from(parser, beanOrClass, propertyName, null);
                        }
                        return false;
                    }
                }));
    }
}
