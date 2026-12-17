package ru.sfedu.horseclub;

public class TestBase {
    protected TestBean createTestBean() {
        return new TestBean("horse", 67);
    }
}
