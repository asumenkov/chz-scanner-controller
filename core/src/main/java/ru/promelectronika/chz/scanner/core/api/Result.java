package ru.promelectronika.chz.scanner.core.api;

public sealed interface Result<T, E> {
    record Success<T, E>(T value) implements Result<T, E> {
    }

    record Failure<T, E>(E error) implements Result<T, E> {
    }

    default boolean isSuccess(){
        return this instanceof Success;
    }

    default T getOrThrow() {
        if (this instanceof Success<T,E> s){
            return s.value;
        }
        throw new IllegalStateException("Attempt to get value from Failure result");
    }

    default E getErrorOrThrow(){
        if (this instanceof Failure<T,E> failure) {
            return failure.error;
        }
        throw new IllegalStateException("Attempt to get error from Success result");
    }

}
