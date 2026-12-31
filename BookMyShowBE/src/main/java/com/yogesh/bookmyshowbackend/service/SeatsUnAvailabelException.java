package com.yogesh.bookmyshowbackend.service;

public class SeatsUnAvailabelException extends RuntimeException{
    public SeatsUnAvailabelException(String msg){
        super(msg);
    }
}
