package fi.vm.sade.eperusteet.amosaa.dto.peruste;

import fi.vm.sade.eperusteet.amosaa.dto.teksti.LokalisoituTekstiDto;
import java.util.List;
import lombok.Data;

@Data
public class KoulutuksenOsaTavoiteRyhmaDto {
    private Long id;
    private LokalisoituTekstiDto otsikko;
    private List<LokalisoituTekstiDto> tavoitteet;
}
