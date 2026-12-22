import * as input from '../input'

const parseBody = (body: unknown): Record<string, unknown> =>
  typeof body === 'string'
    ? JSON.parse(body)
    : (body as Record<string, unknown>)

describe('Liitteiden muokkauksen takaraja (OY-5822)', () => {
  const hakuOid = '1.2.246.562.29.00000000000000000084'
  const parametriUrl = `http://localhost/ohjausparametrit-service/api/v1/rest/parametri/${hakuOid}`
  const asetuksetUrl = `/hakukohderyhmapalvelu/haun-asetukset?hakuOid=${hakuOid}`
  const eiTakarajaa =
    '[cypressid="haun-asetukset-liitteiden-muokkauksen-takaraja-radio-ei-takarajaa-input"]'
  const ilmanTakarajaa = { liitteidenMuokkausIlmanTakarajaa: true }
  const save = '[cypressid="save-ohjausparametrit"]'
  const priorisointi =
    '[cypressid="haun-asetukset-jarjestetyt-hakutoiveet-checkbox"][role="checkbox"]'
  const takarajaInput = 'haun-asetukset-liitteiden-muokkauksen-takaraja-input'
  const takarajaKeys = [
    'PH_LMT',
    'liitteidenMuokkauksenHakukohtainenTakarajaKellonaika',
    'liitteidenMuokkauksenHakemuskohtainenTakarajaKaytossa',
    'liitteidenMuokkauksenHakemuskohtainenTakarajaPaivaa',
    'liitteidenMuokkauksenHakemuskohtainenTakarajaKellonaika',
  ]
  const hakutavat = [
    { nimi: 'jatkuva haku', koodi: 'hakutapa_03#1', sallittu: true },
    { nimi: 'joustava haku', koodi: 'hakutapa_04', sallittu: true },
    { nimi: 'yhteishaku', koodi: 'hakutapa_01#1', sallittu: false },
    { nimi: 'erillishaku', koodi: 'hakutapa_02', sallittu: false },
  ]
  const takarajat = [
    {
      nimi: 'hakukohtainen',
      parametrit: {
        PH_LMT: { value: 14 },
        liitteidenMuokkauksenHakukohtainenTakarajaKellonaika: '16:00',
        liitteidenMuokkauksenHakemuskohtainenTakarajaKaytossa: false,
      },
    },
    {
      nimi: 'hakemuskohtainen',
      parametrit: {
        liitteidenMuokkauksenHakemuskohtainenTakarajaKaytossa: true,
        liitteidenMuokkauksenHakemuskohtainenTakarajaPaivaa: 10,
        liitteidenMuokkauksenHakemuskohtainenTakarajaKellonaika: '12:00',
      },
    },
  ]

  const avaaAsetukset = (
    hakutapa: string,
    takaraja: Record<string, unknown> = {},
    parametritPuuttuvat = false,
    kohdejoukko = 'haunkohdejoukko_23#1',
  ) => {
    cy.mockBrowserRequest({
      method: 'GET',
      path: 'http://localhost/lomake-editori/api/forms',
      fixturePath: 'lomake-editori/get-forms-response.json',
      responseAlias: 'forms',
    })
    cy.mockBrowserRequest({
      method: 'GET',
      path: 'http://localhost/kayttooikeus-service/cas/me',
      fixturePath: 'kayttooikeus-service/get-me-response.json',
      responseAlias: 'me',
    })
    cy.fixture('kouta-internal/get-haku-response.json').then(haku => {
      cy.route2('GET', `http://localhost/kouta-internal/haku/${hakuOid}`, {
        ...haku,
        hakutapaKoodiUri: hakutapa,
        kohdejoukkoKoodiUri: kohdejoukko,
      }).as('haku')
    })
    return cy
      .fixture('ohjausparametrit-service/get-parametri-response.json')
      .then(fixture => {
        const muutParametrit = {
          ...fixture,
          PH_HKP: { date: 1800089340000 },
          sijoittelu: false,
        }
        let parametrit: Record<string, unknown> = {
          ...muutParametrit,
          ...takaraja,
        }
        cy.route2('GET', parametriUrl, request => {
          request.reply(
            parametritPuuttuvat
              ? { statusCode: 404, body: '' }
              : { body: parametrit },
          )
        }).as('getParametrit')
        cy.route2('POST', parametriUrl, request => {
          parametrit = parseBody(request.body)
          request.reply({ statusCode: 200, body: '' })
        }).as('saveParametrit')
        cy.visit(asetuksetUrl)
        cy.wait(['@haku', '@getParametrit'])
        return cy.wrap(muutParametrit)
      })
  }

  beforeEach(() => {
    cy.resetMocks().then(() => cy.login())
  })
  ;['hakutapa_03#1', 'hakutapa_04#1'].forEach(hakutapa => {
    ;['haunkohdejoukko_12#1', 'haunkohdejoukko_12#2'].forEach(kohdejoukko => {
      it(`Estää kk-haun takarajattomuuden myös vanhalla lipulla: ${hakutapa}, ${kohdejoukko}`, () => {
        avaaAsetukset(hakutapa, ilmanTakarajaa, false, kohdejoukko)
        cy.get(eiTakarajaa).should('not.exist')
        cy.get(priorisointi).click()
        cy.get(save).should('be.disabled')
        cy.get(
          '[cypressid="haun-asetukset-liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa-radio-false-input"]',
        ).click()
        cy.get(save).should('not.be.disabled').click()
        cy.wait('@saveParametrit')
          .its('request.body')
          .then(parseBody)
          .then(body => {
            expect(body).not.to.have.property(
              'liitteidenMuokkausIlmanTakarajaa',
            )
            expect(body.PH_LMT).to.deep.equal({ value: 7 })
            expect(
              body.liitteidenMuokkauksenHakemuskohtainenTakarajaKaytossa,
            ).to.equal(false)
          })
        cy.wait('@getParametrit')
        cy.reload()
        cy.wait('@getParametrit')
        cy.get(eiTakarajaa).should('not.exist')
        input.getInput(takarajaInput).should('have.value', '7')
      })
    })
  })

  hakutavat.forEach(({ nimi, koodi, sallittu }) => {
    it(`Näyttää takarajattoman vaihtoehdon vain sallituille hakutavoille: ${nimi}`, () => {
      avaaAsetukset(koodi)
      cy.get(eiTakarajaa).should(sallittu ? 'exist' : 'not.exist')
      if (sallittu) {
        cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
      }
      cy.get(priorisointi).click()
      cy.get(save).should('be.disabled')
    })

    if (sallittu) {
      it(`Ei valitse takarajattomuutta, kun ohjausparametrit puuttuvat: ${nimi}`, () => {
        avaaAsetukset(koodi, {}, true)
        cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
        cy.get(save).should('be.disabled')
      })

      it(`Tunnistaa vanhan PH_LMT-dokumentin hakukohtaiseksi: ${nimi}`, () => {
        avaaAsetukset(koodi, { PH_LMT: { value: 9 } })
        cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
        input.getInput(takarajaInput).should('have.value', '9')
      })

      it(`Edellyttää valintaa myös takarajattomuuslipun ollessa false: ${nimi}`, () => {
        avaaAsetukset(koodi, { liitteidenMuokkausIlmanTakarajaa: false })
        cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
        cy.get(priorisointi).click()
        cy.get(save).should('be.disabled')
      })

      it(`Tallentaa muut asetukset ilman liitteiden takarajaa: ${nimi}`, () => {
        avaaAsetukset(koodi, ilmanTakarajaa).then(muutParametrit => {
          const expected = {
            ...muutParametrit,
            ...ilmanTakarajaa,
            jarjestetytHakutoiveet: true,
          }
          cy.get(priorisointi).click()
          cy.get(save).should('not.be.disabled').click()
          cy.wait('@saveParametrit')
            .its('request.body')
            .then(parseBody)
            .should('deep.equal', expected)
          cy.wait('@getParametrit')
            .its('response.body')
            .then(parseBody)
            .should('deep.equal', expected)
          cy.reload()
          cy.wait('@getParametrit')
          cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'true')
          cy.get(priorisointi).should('have.attr', 'aria-checked', 'true')
        })
      })

      it(`Tallentaa nimenomaisen takarajattomuusvalinnan tyhjään takaraja-asetukseen: ${nimi}`, () => {
        avaaAsetukset(koodi).then(muutParametrit => {
          const expected = { ...muutParametrit, ...ilmanTakarajaa }
          cy.get(eiTakarajaa).click()
          cy.get(save).should('not.be.disabled').click()
          cy.wait('@saveParametrit')
            .its('request.body')
            .then(parseBody)
            .should('deep.equal', expected)
          cy.wait('@getParametrit')
          cy.reload()
          cy.wait('@getParametrit')
          cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'true')
        })
      })

      takarajat.forEach(({ nimi: takarajaNimi, parametrit }) => {
        it(`Poistaa takarajattomuuslipun takarajaa valittaessa: ${nimi}, ${takarajaNimi}`, () => {
          avaaAsetukset(koodi, ilmanTakarajaa).then(muutParametrit => {
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'true')
            const hakemuskohtainen = takarajaNimi === 'hakemuskohtainen'
            const expected = {
              ...muutParametrit,
              liitteidenMuokkauksenHakemuskohtainenTakarajaKaytossa: hakemuskohtainen,
              ...(hakemuskohtainen
                ? {
                    liitteidenMuokkauksenHakemuskohtainenTakarajaPaivaa: 7,
                    liitteidenMuokkauksenHakemuskohtainenTakarajaKellonaika:
                      '15:00',
                  }
                : {
                    PH_LMT: { value: 7 },
                    liitteidenMuokkauksenHakukohtainenTakarajaKellonaika:
                      '15:00',
                  }),
            }
            cy.get(
              `[cypressid="haun-asetukset-liitteiden-muokkauksen-hakemuskohtainen-takaraja-kaytossa-radio-${hakemuskohtainen}-input"]`,
            ).click()
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
            cy.get(save).should('not.be.disabled').click()
            cy.wait('@saveParametrit')
              .its('request.body')
              .then(parseBody)
              .should('deep.equal', expected)
            cy.wait('@getParametrit')
              .its('response.body')
              .then(parseBody)
              .should('deep.equal', expected)
            cy.reload()
            cy.wait('@getParametrit')
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
            input.getInput(takarajaInput).should('have.value', '7')
          })
        })

        it(`Poistaa tallennetun takarajan ja säilyttää muut asetukset: ${nimi}, ${takarajaNimi}`, () => {
          avaaAsetukset(koodi, parametrit).then(muutParametrit => {
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'false')
            input.getInput(takarajaInput).should('be.visible')
            cy.get(eiTakarajaa).click()
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'true')
            input.getInput(takarajaInput).should('not.exist')
            cy.get(save).should('not.be.disabled').click()
            cy.wait('@saveParametrit')
              .its('request.body')
              .then(parseBody)
              .should('deep.equal', { ...muutParametrit, ...ilmanTakarajaa })
            cy.wait('@getParametrit')
              .its('response.body')
              .then(parseBody)
              .should('deep.equal', { ...muutParametrit, ...ilmanTakarajaa })
            cy.reload()
            cy.wait('@getParametrit')
              .its('response.body')
              .then(parseBody)
              .then(body => {
                takarajaKeys.forEach(key => {
                  expect(body).not.to.have.property(key)
                })
              })
            cy.get(eiTakarajaa).should('have.attr', 'aria-checked', 'true')
            input.getInput(takarajaInput).should('not.exist')
          })
        })
      })
    }
  })
})
