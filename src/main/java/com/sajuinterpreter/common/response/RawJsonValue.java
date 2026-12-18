package com.sajuinterpreter.common.response;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.fasterxml.jackson.annotation.JsonValue;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.annotation.JsonDeserialize;

import java.util.Objects;

/**
 * 이미 검증되어 저장된 JSON 문서를 응답 안에 그대로 삽입한다.
 *
 * <p>{@code jsonb} 컬럼에서 읽은 대용량 계산 결과를 Map/JsonNode 트리로 다시 만들지 않기 위한
 * 경계 타입이다. Jackson은 {@link JsonValue}와 {@link JsonRawValue}를 함께 보고 이 문자열을
 * 따옴표로 감싼 문자열이 아니라 원래 JSON 객체로 쓴다.</p>
 */
@JsonDeserialize(using = RawJsonValue.Deserializer.class)
public final class RawJsonValue {

    private final String json;

    private RawJsonValue(String json) {
        this.json = Objects.requireNonNull(json, "json");
    }

    public static RawJsonValue of(String json) {
        return new RawJsonValue(json);
    }

    @JsonValue
    @JsonRawValue
    public String json() {
        return json;
    }

    /** 저장된 상위 스냅샷을 역직렬화해야 하는 드문 관리/백필 경로용이다. */
    public static final class Deserializer extends ValueDeserializer<RawJsonValue> {
        @Override
        public RawJsonValue deserialize(JsonParser parser, DeserializationContext context) {
            JsonNode node = parser.readValueAsTree();
            return RawJsonValue.of(node.isString() ? node.textValue() : node.toString());
        }
    }
}
