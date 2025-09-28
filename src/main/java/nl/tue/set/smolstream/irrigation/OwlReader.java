package nl.tue.set.smolstream.irrigation;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;

import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.ResIterator;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;

import com.github.owlcs.ontapi.jena.vocabulary.RDF;

import nl.tue.set.smolstream.irrigation.data.City;
import nl.tue.set.smolstream.irrigation.data.Config;
import nl.tue.set.smolstream.irrigation.data.Field;

import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFDataMgr;
import org.apache.jena.riot.RDFParser;

public class OwlReader {
    private Model model;
    private String ontologyPath = Config.DOMAIN_FILE;
    private String si = Config.PREFIX;

    private String background;

    private Resource experimentConfig;

    public OwlReader() {
        init();
        readExperimentConfig();
    }

    private void init() {
        // Read domain knowledge
        model = ModelFactory.createDefaultModel();

        try {
            Path p = Path.of(ontologyPath);
            if (Files.exists(p)) {
                background = Files.readString(p, StandardCharsets.UTF_8);
            } else {
                System.err.println("Could not find file for background knowledge: " + p.toAbsolutePath());
            }

            if (background != null && !background.isBlank()) {
                RDFParser.create()
                    .fromString(background)
                    .lang(Lang.TURTLE)
                    .parse(model);
            }
        } catch (Exception ex) {
            throw new RuntimeException("Failed to read ontology from: " + ontologyPath, ex);
        }

        // System.out.println("Ontology loaded with " + model.size() + " statements.");

    }

    public String getBackground() {
        return background;
    }

    public static String readFile(String path) {
        try {
            return new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(path)));
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    public HashMap<String, City> getCityData() {

        Property locatedIn = model.getProperty(si + "locatedIn");
        Property hasName = model.getProperty(si + "hasName");
        Property lat = model.getProperty(si + "latitude");
        Property lon = model.getProperty(si + "longitude");

        // 2) Extract cities from fields
        HashMap<String, City> cityData = new HashMap<>();        
        Resource fieldClass = model.getResource(si + "Field");

        ResIterator fields = model.listResourcesWithProperty(RDF.type, fieldClass);
        while (fields.hasNext()) {
            Resource field = fields.next();
            Statement cityStmt = field.getProperty(locatedIn);
            if (cityStmt != null && cityStmt.getObject().isResource()) {
                Resource cityRes = cityStmt.getObject().asResource();
                Statement nameStmt = cityRes.getProperty(hasName);
                if (nameStmt != null && nameStmt.getObject().isLiteral()) {
                    String cityName = nameStmt.getString();
                    Statement latStmt = cityRes.getProperty(lat);
                    Statement lonStmt = cityRes.getProperty(lon);
                    if (latStmt != null && latStmt.getObject().isLiteral() &&
                        lonStmt != null && lonStmt.getObject().isLiteral()) {
                        double latitude = latStmt.getDouble();
                        double longitude = lonStmt.getDouble();
                        cityData.put(cityName, new City(cityName, latitude, longitude));
                    } else {
                        System.out.println("City " + cityName + " missing coordinates.");
                    }
                }
            }
        }

        if (cityData.isEmpty()) {
            System.out.println("No cities found in ontology.");
        }
        return cityData;
    }

    public HashMap<String, Field> getFieldData(HashMap<String, City> cityData) {
        
        Property hasName = model.getProperty(si + "hasName");
        Property locatedIn = model.getProperty(si + "locatedIn");
        Property moistLow = model.getProperty(si + "moistLow");
        Property moistHigh = model.getProperty(si + "moistHigh");
        Property rain3hMax = model.getProperty(si + "rain3hMax");

        HashMap<String, Field> fieldData = new HashMap<>();
        Resource fieldClass = model.getResource(si + "Field");

        ResIterator fields = model.listResourcesWithProperty(RDF.type, fieldClass);
        while (fields.hasNext()) {
            Resource field = fields.next();
            Statement nameStmt = field.getProperty(hasName);
            Statement cityStmt = field.getProperty(locatedIn);
            Statement moistLowStmt = field.getProperty(moistLow);
            Statement moistHighStmt = field.getProperty(moistHigh);
            Statement rain3hMaxStmt = field.getProperty(rain3hMax);
            if (nameStmt != null && nameStmt.getObject().isLiteral() &&
                cityStmt != null && cityStmt.getObject().isResource() &&
                moistLowStmt != null && moistLowStmt.getObject().isLiteral() &&
                moistHighStmt != null && moistHighStmt.getObject().isLiteral() &&
                rain3hMaxStmt != null && rain3hMaxStmt.getObject().isLiteral()) {
                String fieldName = nameStmt.getString();
                String cityName = cityStmt.getObject().asResource().getLocalName();
                double moistLowValue = moistLowStmt.getDouble();
                double moistHighValue = moistHighStmt.getDouble();
                double rain3hMaxValue = rain3hMaxStmt.getDouble();
                fieldData.put(fieldName, new Field(fieldName, cityData.get(cityName), moistLowValue, moistHighValue, rain3hMaxValue));
            }
        }

        if (fieldData.isEmpty()) {
            System.out.println("No fields found in ontology.");
        }
        return fieldData;
    }


    private void readExperimentConfig() {
        experimentConfig = model.getResource(si + "Config");
        if (experimentConfig == null) {
            throw new IllegalStateException("Config individual not found in ontology");
        }
    }

    private long readLong(String propName) {
        // assume experimentConfig is not null
        Property p = model.getProperty(propName);
        long l = experimentConfig.getProperty(p).getLong();
        return l;
    }
    public Config getExperimentConfig() {
        // Extract experiment config
        if (experimentConfig == null) {
            experimentConfig = model.getResource(si + "Config");
            if (experimentConfig == null) {
                throw new IllegalStateException("Config individual not found in ontology");
            }
        }
        
        long startsAtS = readLong(si + "startsAtS");
        long endsAtS = readLong(si + "endsAtS");
        long weatherTickS = readLong(si + "weatherTickS");
        long sensorTickS = readLong(si + "sensorTickS");
        long tickS = readLong(si + "tickS");
        return new Config(startsAtS, endsAtS, weatherTickS, sensorTickS, tickS);
    }

    public HashMap<String, Double> readIrrigationsFromSmol(Model smolModel) {
        HashMap<String, Double> fieldIrrigations = new HashMap<>();
        Property hasName = smolModel.getProperty(model.getNsPrefixURI("prog") + "Field_name");
        Property hasIrrigation = smolModel.getProperty(model.getNsPrefixURI("prog") + "Field_irrigation");
        Resource fieldClass = smolModel.getResource(model.getNsPrefixURI("prog") + "Field");
        ResIterator fields = smolModel.listResourcesWithProperty(RDF.type, fieldClass);
        while (fields.hasNext()) {
            Resource field = fields.next();
            Statement nameStmt = field.getProperty(hasName);
            Statement irrigationStmt = field.getProperty(hasIrrigation);
            if (nameStmt != null && nameStmt.getObject().isLiteral() &&
                irrigationStmt != null && irrigationStmt.getObject().isLiteral()) {
                String fieldName = nameStmt.getString();
                double irrigation = irrigationStmt.getDouble();
                fieldIrrigations.put(fieldName, irrigation);
            }
        }
        return fieldIrrigations;
    }

    public HashMap<String, String> getFieldCityMap() {
        Property locatedIn = model.getProperty(si + "locatedIn");
        Property hasName = model.getProperty(si + "hasName");

        HashMap<String, String> fieldCityMap = new HashMap<>();
        Resource fieldClass = model.getResource(si + "Field");

        ResIterator fields = model.listResourcesWithProperty(RDF.type, fieldClass);
        while (fields.hasNext()) {
            Resource field = fields.next();
            String fieldName = field.getLocalName();
            Statement cityStmt = field.getProperty(locatedIn);
            if (cityStmt != null && cityStmt.getObject().isResource()) {
                Resource cityRes = cityStmt.getObject().asResource();
                Statement nameStmt = cityRes.getProperty(hasName);
                if (nameStmt != null && nameStmt.getObject().isLiteral()) {
                    String cityName = nameStmt.getString();
                    fieldCityMap.put(fieldName, cityName);
                }
            }
        }

        if (fieldCityMap.isEmpty()) {
            System.out.println("No fields found in ontology.");
        }
        return fieldCityMap;
    }
}
