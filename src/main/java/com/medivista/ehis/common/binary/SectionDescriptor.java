package com.medivista.ehis.common.binary;

/** Section table row describing a payload slice within a clinical package. */
public record SectionDescriptor(int index, int type, int encoding, long offset, int length, String name) {

}
