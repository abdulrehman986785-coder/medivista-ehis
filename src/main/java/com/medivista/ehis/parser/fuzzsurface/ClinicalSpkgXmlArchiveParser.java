package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

/**
 * Parses ESPK clinical supplier / return-request XML bundles from archive chunks.
 */
public final class ClinicalSpkgXmlArchiveParser {

    public void parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 8) {
            throw new BinaryParseException("spkg xml too short");
        }
        String xml = new String(data);
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(xml)));
            Element root = doc.getDocumentElement();
            if (root != null) {
                root.normalize();
            }
        } catch (BinaryParseException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BinaryParseException("spkg xml parse failed: " + ex.getMessage());
        }
    }
}
