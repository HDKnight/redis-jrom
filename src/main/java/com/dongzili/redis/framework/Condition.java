package com.dongzili.redis.framework;

public class Condition {

        String field;
        Operator operator;
        Object value;
        
        Condition(String field, Operator operator, Object value) {
            this.field = field;
            this.operator = operator;
            this.value = value;
        }
        public String getField() {
            return field;
        }

        public Operator getOperator() { return operator; }

        public Object getValue() {
            return value;
        }
    }