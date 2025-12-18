package org.example;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Properties {

    private String port;
    private int baud;
    private String par;
    private int db;
    private float sb;
    private int allowCate;
    private boolean isAutoReply;
    private boolean isNormalized;
    private boolean isInsertHex;

}
