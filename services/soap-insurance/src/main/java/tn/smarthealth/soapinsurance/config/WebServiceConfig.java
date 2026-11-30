package tn.smarthealth.soapinsurance.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@Configuration
public class WebServiceConfig {

    @Bean
    public XsdSchema insuranceSchema() {
        return new SimpleXsdSchema(new ClassPathResource("insurance.xsd"));
    }

    // Bean name = WSDL name: published at /ws/insurance.wsdl
    @Bean(name = "insurance")
    public DefaultWsdl11Definition insuranceWsdl(XsdSchema insuranceSchema) {
        DefaultWsdl11Definition wsdl = new DefaultWsdl11Definition();
        wsdl.setPortTypeName("InsurancePort");
        wsdl.setLocationUri("/ws");
        wsdl.setTargetNamespace("http://smarthealth.tn/insurance");
        wsdl.setSchema(insuranceSchema);
        return wsdl;
    }
}