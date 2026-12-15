package fi.vm.sade.eperusteet.amosaa.service.tuva;

import com.fasterxml.jackson.databind.ObjectMapper;
import fi.vm.sade.eperusteet.amosaa.domain.KoulutusTyyppi;
import fi.vm.sade.eperusteet.amosaa.domain.SisaltoTyyppi;
import fi.vm.sade.eperusteet.amosaa.domain.koulutustoimija.Opetussuunnitelma;
import fi.vm.sade.eperusteet.amosaa.domain.koulutustoimija.OpsTyyppi;
import fi.vm.sade.eperusteet.amosaa.domain.teksti.Kieli;
import fi.vm.sade.eperusteet.amosaa.domain.teksti.SisaltoViite;
import fi.vm.sade.eperusteet.amosaa.dto.koulutustoimija.OpetussuunnitelmaBaseDto;
import fi.vm.sade.eperusteet.amosaa.dto.koulutustoimija.SisaltoviiteLaajaDto;
import fi.vm.sade.eperusteet.amosaa.dto.peruste.KoulutusOsanKoulutustyyppi;
import fi.vm.sade.eperusteet.amosaa.dto.peruste.KoulutusOsanTyyppi;
import fi.vm.sade.eperusteet.amosaa.dto.teksti.KoulutuksenOsaDto;
import fi.vm.sade.eperusteet.amosaa.dto.teksti.LokalisoituTekstiDto;
import fi.vm.sade.eperusteet.amosaa.dto.teksti.SisaltoViiteDto;
import fi.vm.sade.eperusteet.amosaa.repository.koulutustoimija.OpetussuunnitelmaRepository;
import fi.vm.sade.eperusteet.amosaa.repository.teksti.SisaltoviiteRepository;
import fi.vm.sade.eperusteet.amosaa.service.external.EperusteetService;
import fi.vm.sade.eperusteet.amosaa.service.koulutustoimija.OpetussuunnitelmaService;
import fi.vm.sade.eperusteet.amosaa.service.ops.OpetussuunnitelmaDispatcher;
import fi.vm.sade.eperusteet.amosaa.service.ops.SisaltoViiteService;
import fi.vm.sade.eperusteet.amosaa.service.peruste.OpetussuunnitelmaPerustePaivitysService;
import fi.vm.sade.eperusteet.amosaa.service.util.CollectionUtil;
import fi.vm.sade.eperusteet.amosaa.test.AbstractIntegrationTest;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.Rollback;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Transactional
public class TelmaValmentavaOpsitIT extends AbstractIntegrationTest {

    private ObjectMapper objectMapper;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private SisaltoViiteService sisaltoViiteService;

    @Autowired
    private OpetussuunnitelmaService opetussuunnitelmaService;

    @Autowired
    private OpetussuunnitelmaRepository opetussuunnitelmaRepository;

    @Autowired
    private EperusteetService eperusteetService;

    @Autowired
    private OpetussuunnitelmaDispatcher dispatcher;

    @Autowired
    private SisaltoviiteRepository sisaltoviiteRepository;

    @Test
    @Rollback
    public void test_createTelmaValmentavaPohja() {
        useProfileOPH();
        OpetussuunnitelmaBaseDto pohjaOps = createOpetussuunnitelma(ops -> {
            ops.setPerusteId(76092l);
            ops.setTyyppi(OpsTyyppi.OPSPOHJA);
            ops.setKoulutustyyppi(KoulutusTyyppi.TELMA_VALMENTAVA);
        });
        assertThat(pohjaOps.getPeruste().getKoulutustyyppi()).isEqualTo(KoulutusTyyppi.TELMA_VALMENTAVA);
        fi.vm.sade.eperusteet.amosaa.dto.peruste.KoulutuksenOsaDto perusteenOsa =
                (fi.vm.sade.eperusteet.amosaa.dto.peruste.KoulutuksenOsaDto) eperusteetService.getPerusteenOsa(pohjaOps.getPeruste().getId(), 76241L);
        assertThat(perusteenOsa.getTavoiteryhmat()).hasSize(1);
        assertThat(perusteenOsa.getTavoiteryhmat().get(0).getOtsikko().get(Kieli.FI)).isEqualTo("Ryhmä");
        assertThat(perusteenOsa.getTavoiteryhmat().get(0).getTavoitteet().get(0).get(Kieli.FI)).isEqualTo("Ryhmitelty tavoite");
        assertThat(new ObjectMapper().valueToTree(perusteenOsa).at("/tavoiteryhmat/0/otsikko/fi").asText()).isEqualTo("Ryhmä");
        List<SisaltoviiteLaajaDto> sisaltoviitteet = sisaltoViiteService.getSisaltoViitteet(pohjaOps.getKoulutustoimija().getId(), pohjaOps.getId(), SisaltoviiteLaajaDto.class);

        assertThat(sisaltoviitteet).hasSize(9);

        checkSisaltoviiteSisallot(sisaltoviitteet);
    }

    @Test
    @Rollback
    public void test_createTelmaValmentavaPohja_peruste_paivitys() {
        useProfileOPH();
        OpetussuunnitelmaBaseDto pohjaOps = createOpetussuunnitelma(ops -> {
            ops.setPerusteId(76092l);
            ops.setTyyppi(OpsTyyppi.OPSPOHJA);
            ops.setKoulutustyyppi(KoulutusTyyppi.TELMA_VALMENTAVA);
        });

        useProfileTuva();
        OpetussuunnitelmaBaseDto telmaOps = createOpetussuunnitelma(ops -> {
            ops.setPerusteId(null);
            ops.setTyyppi(OpsTyyppi.OPS);
            ops.setOpsId(pohjaOps.getId());
            ops.setKoulutustyyppi(KoulutusTyyppi.TELMA_VALMENTAVA);
        });

        Opetussuunnitelma opetussuunnitelma = opetussuunnitelmaRepository.findOne(telmaOps.getId());

        SisaltoViite root = sisaltoviiteRepository.findOneRoot(opetussuunnitelmaRepository.findOne(telmaOps.getId()));
        List<SisaltoViite> sisaltoviitteet = sisaltoviiteRepository.findAllByOwnerId(telmaOps.getId());

        root.getLapset().addAll(CollectionUtil.treeToStream(sisaltoviitteet, SisaltoViite::getLapset)
                .filter(viite -> viite.getTyyppi().equals(SisaltoTyyppi.KOULUTUKSENOSA))
                .peek(koulutuksenosa -> {
                    koulutuksenosa.setVanhempi(root);
                    sisaltoviiteRepository.save(koulutuksenosa);
                }).collect(Collectors.toList()));

        SisaltoViite koulutuksenosat = CollectionUtil.treeToStream(sisaltoviitteet, SisaltoViite::getLapset)
                .filter(viite -> viite.getTyyppi().equals(SisaltoTyyppi.KOULUTUKSENOSAT))
                        .findFirst().get();
        koulutuksenosat.setLapset(new ArrayList<>());
        sisaltoviiteRepository.save(koulutuksenosat);
        opetussuunnitelma.getSisaltoviitteet().clear();
        opetussuunnitelma.getSisaltoviitteet().addAll(sisaltoviitteet);
        opetussuunnitelmaRepository.save(opetussuunnitelma);

        assertThat(koulutuksenosat.getLapset()).hasSize(0);
        dispatcher.get(opetussuunnitelma.getOpsKoulutustyyppi(), OpetussuunnitelmaPerustePaivitysService.class).paivitaOpetussuunnitelma(telmaOps.getId(), eperusteetService.getPerusteKaikki(opetussuunnitelma.getPeruste().getId()));
        assertThat(koulutuksenosat.getLapset()).hasSize(6);
    }


    @Test
    public void test_createTelmaValmentavaOps() {
        useProfileOPH();
        OpetussuunnitelmaBaseDto pohjaOps = createOpetussuunnitelma(ops -> {
            ops.setPerusteId(76092l);
            ops.setTyyppi(OpsTyyppi.OPSPOHJA);
            ops.setKoulutustyyppi(KoulutusTyyppi.TELMA_VALMENTAVA);
        });

        useProfileTuva();
        OpetussuunnitelmaBaseDto telmaOps = createOpetussuunnitelma(ops -> {
            ops.setPerusteId(null);
            ops.setTyyppi(OpsTyyppi.OPS);
            ops.setOpsId(pohjaOps.getId());
            ops.setKoulutustyyppi(KoulutusTyyppi.TELMA_VALMENTAVA);
        });

        List<SisaltoviiteLaajaDto> sisaltoviitteet = sisaltoViiteService.getSisaltoViitteet(telmaOps.getKoulutustoimija().getId(), telmaOps.getId(), SisaltoviiteLaajaDto.class);

        assertThat(sisaltoviitteet).hasSize(10);
        List<SisaltoviiteLaajaDto> koulutuksenosat = sisaltoviitteet.stream().filter(viite -> SisaltoTyyppi.KOULUTUKSENOSAT.equals(viite.getTyyppi())).collect(Collectors.toList());
        assertThat(koulutuksenosat).hasSize(1);
        SisaltoViiteDto.Matala koulutuksenosatViite = sisaltoViiteService.getSisaltoViite(telmaOps.getKoulutustoimija().getId(), telmaOps.getId(), koulutuksenosat.get(0).getId());
        assertThat(koulutuksenosatViite.getLapset()).hasSize(6);

        checkSisaltoviiteSisallot(sisaltoviitteet);
    }

    private void checkSisaltoviiteSisallot(List<SisaltoviiteLaajaDto> sisaltoviitteet) {
        List<SisaltoviiteLaajaDto> tekstikappaleet = sisaltoviitteet.stream().filter(viite -> SisaltoTyyppi.TEKSTIKAPPALE.equals(viite.getTyyppi()) && viite.getTekstiKappale() != null).collect(Collectors.toList());
        List<SisaltoviiteLaajaDto> koulutuksenosat = sisaltoviitteet.stream().filter(viite -> SisaltoTyyppi.KOULUTUKSENOSA.equals(viite.getTyyppi())).collect(Collectors.toList());
        List<SisaltoviiteLaajaDto> laajaalaisetosaamiset = sisaltoviitteet.stream().filter(viite -> SisaltoTyyppi.LAAJAALAINENOSAAMINEN.equals(viite.getTyyppi())).collect(Collectors.toList());

        assertThat(tekstikappaleet).hasSize(1);
        assertThat(koulutuksenosat).hasSize(6);
        assertThat(laajaalaisetosaamiset).hasSize(1);

        assertThat(tekstikappaleet).extracting("tekstiKappale.nimi.tekstit")
                .containsExactlyInAnyOrder(
                        LokalisoituTekstiDto.of("tekstikappale11").getTeksti());

        assertThat(laajaalaisetosaamiset).extracting("tuvaLaajaAlainenOsaaminen.nimiKoodi")
                .containsExactlyInAnyOrder(
                        "tutkintokoulutukseenvalmentavakoulutuslaajaalainenosaaminen_005");
        assertThat(koulutuksenosat).extracting("koulutuksenosa.nimi.tekstit")
                .containsExactlyInAnyOrder(
                        LokalisoituTekstiDto.of("Opiskelu- ja urasuunnittelutaidot").getTeksti(),
                        LokalisoituTekstiDto.of("Henkilökohtainen opiskelusuunnitelma").getTeksti(),
                        LokalisoituTekstiDto.of("Erityinen tuki").getTeksti(),
                        LokalisoituTekstiDto.of("opiskeluhuolto").getTeksti(),
                        LokalisoituTekstiDto.of("koulutuksen järjestäjän suunnitelmaa").getTeksti(),
                        LokalisoituTekstiDto.of("Valinnaiset koulutuksen osat").getTeksti());

        assertThat(koulutuksenosat).extracting("koulutuksenosa.nimiKoodi")
                .containsExactlyInAnyOrder(
                        "koulutuksenosattuva_101",
                        null,
                        null,
                        null,
                        null,
                        "koulutuksenosattuva_104");


        KoulutuksenOsaDto koulutuksenosa = koulutuksenosat.stream()
                .filter(ko -> ko.getKoulutuksenosa().getNimi().getTeksti().get(Kieli.FI).equals("Opiskelu- ja urasuunnittelutaidot"))
                .findFirst().get().getKoulutuksenosa();
        assertThat(koulutuksenosa.getKuvaus().get(Kieli.FI)).isEqualTo(LokalisoituTekstiDto.of("<p>kuvausteksti</p>").get(Kieli.FI));
        assertThat(koulutuksenosa.getLaajuusMinimi()).isEqualTo(1);
        assertThat(koulutuksenosa.getLaajuusMaksimi()).isEqualTo(5);
        assertThat(koulutuksenosa.getKoulutusOsanKoulutustyyppi()).isEqualTo(KoulutusOsanKoulutustyyppi.TELMA);
        assertThat(koulutuksenosa.getKoulutusOsanTyyppi()).isEqualTo(KoulutusOsanTyyppi.YHTEINEN);
        assertThat(koulutuksenosa.getTavoitteet()).hasSize(1);
        assertThat(koulutuksenosa.getTavoitteet()).extracting("tekstit")
                .containsExactlyInAnyOrder(
                        LokalisoituTekstiDto.of("tavoite1").getTeksti());
        assertThat(koulutuksenosa.getLaajaAlaisenOsaamisenKuvaus().get(Kieli.FI)).isEqualTo(LokalisoituTekstiDto.of("<p>laaja</p>").get(Kieli.FI));
        assertThat(koulutuksenosa.getKeskeinenSisalto().get(Kieli.FI)).isEqualTo(LokalisoituTekstiDto.of("<p>keski</p>").get(Kieli.FI));
        assertThat(koulutuksenosa.getArvioinninKuvaus().get(Kieli.FI)).isEqualTo(LokalisoituTekstiDto.of("<p>osa</p>").get(Kieli.FI));
    }
}
