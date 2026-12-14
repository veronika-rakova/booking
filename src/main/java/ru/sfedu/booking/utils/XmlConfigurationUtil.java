package ru.sfedu.booking.utils;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.apache.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import ru.sfedu.booking.Constants;

public class XmlConfigurationUtil extends AbstractConfigurationUtil {

    private static final Logger log = Logger.getLogger(XmlConfigurationUtil.class);

    public XmlConfigurationUtil() {
        super(Constants.XML_CONFIG_PATH, Constants.DEFAULT_XML_CONFIG);
        log.debug("XmlConfigurationUtil[0]: created");
    }

    private Optional<Document> load() {
        log.debug("load[0]: start");
        Optional<Reader> reader = openReader();
        if (reader.isEmpty()) {
            log.warn("load[1]: configuration is not available");
            return Optional.empty();
        }
        try (Reader input = reader.get()) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature(Constants.XML_FEATURE_DISALLOW_DOCTYPE, true);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new InputSource(input));
            log.debug("load[2]: xml loaded, root = " + document.getDocumentElement().getTagName());
            return Optional.of(document);
        } catch (IOException | ParserConfigurationException | SAXException e) {
            log.error("load[3]: cannot read xml: " + e.getMessage());
            return Optional.empty();
        }
    }

    private List<Element> childElements(Element parent) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i).getNodeType() == Node.ELEMENT_NODE) {
                result.add((Element) nodes.item(i));
            }
        }
        return result;
    }

    private Optional<Element> findElement(String key) {
        log.debug("findElement[0]: start, key = " + key);
        Optional<Document> document = load();
        if (document.isEmpty() || key == null) {
            return Optional.empty();
        }
        Element current = document.get().getDocumentElement();
        for (String part : key.split(Pattern.quote(Constants.KEY_PATH_SEPARATOR))) {
            current = findChild(current, part);
            log.debug("findElement[1]: part = " + part + ", found = " + (current != null));
            if (current == null) {
                return Optional.empty();
            }
        }
        return Optional.of(current);
    }

    private Element findChild(Element parent, String tagName) {
        for (Element child : childElements(parent)) {
            if (child.getTagName().equals(tagName)) {
                return child;
            }
        }
        return null;
    }

    @Override
    public Optional<String> getString(String key) {
        log.debug("getString[0]: start, key = " + key);
        Optional<Element> element = findElement(key);
        if (element.isEmpty() || !childElements(element.get()).isEmpty()) {
            log.warn("getString[1]: key not found or is not a value: " + key);
            return Optional.empty();
        }
        String value = element.get().getTextContent().trim();
        log.debug("getString[2]: key = " + key + ", value = " + value);
        return Optional.of(value);
    }

    @Override
    public List<String> getList(String key) {
        log.debug("getList[0]: start, key = " + key);
        Optional<Element> element = findElement(key);
        if (element.isEmpty()) {
            log.warn("getList[1]: key not found: " + key);
            return new ArrayList<>();
        }
        List<String> result = childElements(element.get()).stream()
                .filter(item -> item.getTagName().equals(Constants.XML_ITEM_TAG))
                .map(item -> item.getTextContent().trim())
                .collect(Collectors.toList());
        log.debug("getList[2]: result = " + result);
        return result;
    }

    @Override
    public Map<Integer, String> getMap(String key) {
        log.debug("getMap[0]: start, key = " + key);
        Map<Integer, String> result = new LinkedHashMap<>();
        Optional<Element> element = findElement(key);
        if (element.isEmpty()) {
            log.warn("getMap[1]: key not found: " + key);
            return result;
        }
        for (Element item : childElements(element.get())) {
            if (item.getTagName().equals(Constants.XML_ITEM_TAG) && item.hasAttribute(Constants.XML_KEY_ATTRIBUTE)) {
                parseKey(item.getAttribute(Constants.XML_KEY_ATTRIBUTE))
                        .ifPresent(number -> result.put(number, item.getTextContent().trim()));
            }
        }
        log.debug("getMap[2]: result = " + result);
        return result;
    }
}