/**
 * ARMAMENTO BÉLICO - UNDERGROUND ZINE SINCE 2008
 * Core JavaScript Engine: State Management, i18n, Cart, WhatsApp & PayPal checkout
 * Pure Vanilla JS - No Frameworks
 */

(function () {
  'use strict';

  // --- CATÁLOGO DINÂMICO INJETADO PELO BACKEND (#catalog-page-data e #store-config-data) ---
  // REGRA OFICIAL: Edições em PT (R$ / BRL) vs Edições em EN (€ / EUR)

  // Anos completos desde junho de 2008 (mesma regra de PublicPagesController e index.html)
  const _now = new Date();
  const ANOS_DE_ATIVIDADE = Math.max(0, _now.getFullYear() - 2008 - (_now.getMonth() < 5 ? 1 : 0));

  // --- DICIONÁRIO DE TRADUÇÃO I18N ---
  const TRANSLATIONS = {
    pt: {
      site_tagline: 'Fanzine Impresso de Metal Extremo • Desde 2008',
      nav_home: 'Início',
      nav_history: 'História',
      nav_archive: 'Edições e loja',
      nav_news: 'Notícias',
      nav_events: 'Eventos',
      nav_subscription: 'Assinatura',
      nav_allies: 'Aliados',
      cart_title: 'Necrocarrinho',
      cart_empty: 'Seu caixão está vazio. Nenhum fanzine adicionado.',
      cart_total: 'Total da Blasfêmia:',
      cart_btn_add: 'Comprar Cópia',
      cart_btn_added: 'Adicionado!',
      cart_sold_out: 'Esgotado',
      cart_checkout_whatsapp: 'Finalizar Pedido via WhatsApp',
      hero_title: 'Armamento Bélico Zine',
      hero_manifesto: 'O fanzine físico e impresso mais ativo do underground brasileiro. Desde 2008 registrando o sangue, o suor e a podridão do Death Metal, Black Metal e demais gêneros da música extrema.',
      hero_cta_buy: 'Comprar Edição Atual',
      hero_cta_archive: 'Explorar Coleção Completa',
      hero_follow_us: 'Siga nas redes:',
      section_editions_title: 'Lançamentos recentes disponíveis',
      section_editions_sub: 'Tiragens limitadas • Nada digital, apenas impresso',
      section_editions_all: 'Conferir todas as edições',
      youtube_title: 'Canal Oficial do Armamento Bélico no YouTube',
      youtube_desc: 'Apresentações das edições lançadas, comentários de materiais diversos e sons das bandas entrevistadas.',
      youtube_btn: 'Inscreva-se no Canal',
      news_section_title: 'Últimas Manifestações do Underground',
      news_section_sub: 'Resenhas, comunicados de gravadoras e anúncios exclusivos',
      news_feed_tag: 'DESPACHOS DAS TREVAS',
      news_read_all: 'Ver Todas as Notícias',
      news_read_more: 'Ler Matéria Completa ☠',
      news_back_feed: '← Voltar ao Feed de Notícias',
      news_meta_by: 'Por:',
      news_meta_category: 'Categoria:',
      news_search_label: 'Buscar notícias',
      news_search_placeholder: 'Buscar por banda, título, categoria ou tag...',
      news_search_btn: 'Buscar',
      news_clear_filters: 'Limpar filtros',
      news_empty_title: 'Nenhuma notícia encontrada',
      news_empty_text: 'Não há despachos publicados que correspondam aos filtros selecionados no momento.',
      news_page_prev: '← Anterior',
      news_page_next: 'Próxima →',
      news_page_label: 'Página',
      footer_cult: 'Desde 2008 - ' + new Date().getFullYear() + ' • Armamento Bélico Fanzine • O Verdadeiro Culto ao Underground',
      footer_dev_prefix: 'Desenvolvido com devoção e ódio por',
      footer_dev_suffix: 'Puro metal infernal.',
      footer_privacy: 'Privacidade & Cookies',
      archive_title: 'Arquivo do Necrotério - Todas as Edições',
      archive_sub: 'O registro histórico de ' + ANOS_DE_ATIVIDADE + ' anos de publicações impressas',
      archive_filter_all: 'Todas as Edições',
      archive_filter_stock: 'Apenas em Estoque',
      archive_filter_sold: 'Esgotados',
      archive_filter_year_label: 'Filtrar por ano da revista',
      archive_filter_year_all: 'Todos os Anos',
      archive_pagination_nav: 'Paginação de edições',
      archive_page_prev: '← Anterior',
      archive_page_next: 'Próxima →',
      archive_clear_filters: 'Limpar filtros',
      subscription_title: 'Assine o Armamento Bélico',
      subscription_sub: 'Consolide sua jornada pela literatura underground: torne-se assinante e veja o pacto infernal ser consumado.',
      subscription_warning: 'Ainda não disponível para este idioma. No momento, as assinaturas são possíveis apenas com as edições em português do Brasil.',
      history_title: 'A Trajetória do Armamento Bélico',
      history_sub: 'Décadas de resistência e culto às velhas tradições das mídias físicas',
      history_logos_tag: 'IDENTIDADE PROFANA',
      history_logos_title: 'Evolução das Logos do Armamento Bélico',
      history_logos_sub: 'Todas as insígnias utilizadas pelo fanzine, suas respectivas edições lançadas e o período de uso de cada fase',
      history_logo_period_label: 'Período de uso:',
      history_logo_issues_label: 'Edições lançadas:',
      allies_title: 'Pactos & Aliados do Cenário',
      allies_sub: 'Selos, gravadoras e fanzines irmãos que mantêm a chama profana acesa',
      allies_intro: 'O Armamento Bélico não mantém parcerias comerciais espúrias com corporações da grande mídia. Todos os aliados listados abaixo compartilham do mesmo juramento: devoção ao formato físico, apoio leal às bandas sem concessões e repúdio total à esterilização do underground.',
      allies_visit_btn: 'Visitar Cripta ↗',
      allies_empty: 'Nenhum aliado cadastrado no momento.',
      privacy_title: 'Manifesto de Privacidade & Cookies',
      privacy_sub: 'Respeito irrestrito ao submundo e à privacidade do headbanger',
      cta_tag: 'PACTO DE APOIO CONTÍNUO',
      cta_mini_tag: 'TIRAGENS FÍSICAS LIMITADAS',
      cta_title: 'Assine o Armamento Bélico Zine',
      cta_desc: 'Faça parte do culto físico ao Metal da Morte e receba cada manifestação impressa na sua morada sem risco de esgotamento.',
      cta_price_period: '/ mês (Assinatura Anual • Pix)',
      cta_guarantee: 'Plano único de 12 meses (R$ 20/mês no Pix recorrente ou R$ 22/mês no cartão de crédito). Somente edições em português (Brasil).',
      cta_feat_1_b: '4 Edições no Ano:',
      cta_feat_1_t: '12 meses de assinatura com 4 edições entregues: 1 edição a cada 3 meses de pagamento.',
      cta_feat_2_b: 'Pix ou Cartão de Crédito:',
      cta_feat_2_t: 'R$ 20,00/mês via Pix recorrente ou R$ 22,00/mês no cartão de crédito (para cobrir taxas).',
      cta_feat_3_b: 'Envio pelos Correios:',
      cta_feat_3_t: 'Despacho após a conclusão de cada ciclo de 3 meses pagos e o lançamento da respectiva edição.',
      cta_feat_4_b: 'Brindes Inclusos:',
      cta_feat_4_t: 'A assinatura inclui brindes, que variam conforme a disponibilidade de cada remessa.',
      cta_btn: 'Garantir Assinatura • R$ 20/mês',
      cta_btn_wa: 'Selar via WhatsApp',
      cta_art_caption: 'O Baphomet aprova: sabedoria profana e metal extremo impresso em suas garras.',
      events_tag: 'AGENDA DO SUBTERRÂNEO',
      events_title: 'Eventos de Música Extrema',
      events_subtitle: 'Shows, festivais e rituais do underground nacional. Eventos futuros aparecem primeiro e passam a "Já aconteceu" automaticamente no dia seguinte.',
      events_rules_title: 'Regras Obrigatórias para Cadastro de Eventos',
      events_filter_state_label: 'Filtrar por Estado (UF):',
      events_filter_all_states: 'Todos os Estados',
      events_filter_status_label: 'Status:',
      events_cta_submit: 'Cadastrar Evento',
      events_form_title: 'Cadastrar Novo Evento',
      events_form_subtitle: 'Preencha todos os dados abaixo. Após o envio, o evento ficará aguardando aprovação manual antes de aparecer na agenda.',
      nav_suggest: 'Indique uma Horda',
      suggest_tag: 'CURADORIA SUBTERRÂNEA',
      suggest_title: 'Indique uma Horda',
      suggest_subtitle: 'Conhece alguma banda de Metal Extremo com material físico lançado que gostaria de ler uma entrevista no Armamento Bélico Zine? Envie sua indicação abaixo.',
      suggest_rules_tag: 'CRITÉRIOS DO ZINE',
      suggest_rules_title: 'Orientações para Indicação de Bandas',
      suggest_form_tag: 'SUGESTÃO PARA ENTREVISTA',
      suggest_form_title: 'Formulário de Indicação',
      suggest_form_subtitle: 'Informe os dados da horda, o título do lançamento físico e um link para audição.',
      suggest_field_name: 'Nome da Banda',
      suggest_field_country: 'País',
      suggest_field_region: 'Estado / Região (opcional)',
      suggest_field_release: 'Título do Material Físico Lançado',
      suggest_field_url: 'Link para Ouvir a Banda na Internet',
      suggest_submit_btn: 'Enviar Indicação',
      suggest_list_tag: 'REGISTRO DE INDICAÇÕES',
      suggest_list_title: 'Hordas Já Indicadas',
      suggest_rule_1_title: 'Material Físico Lançado:',
      suggest_rule_1_text: 'Priorizamos hordas que possuam ao menos um registro físico (CD, K7, Vinil ou Split/Demo em mídia física).',
      suggest_rule_2_title: 'Sonoridade Extrema:',
      suggest_rule_2_text: 'Death Metal, Black Metal, Grindcore, Doom, Thrash/Crossover e vertentes underground sem vínculo comercial ou letras cristãs.',
      suggest_rule_3_title: 'Sem Duplicidade:',
      suggest_rule_3_text: 'O sistema verifica automaticamente se a banda já foi entrevistada em alguma edição publicada ou já consta no radar de indicações.',
      suggest_hint_name: 'Informe o nome oficial da horda (mínimo 2 caracteres).',
      suggest_err_name: 'Informe o nome da banda (mínimo 2 caracteres).',
      suggest_hint_country: 'País de origem da banda (usado na verificação de duplicidade).',
      suggest_err_country: 'Informe o país de origem da banda.',
      suggest_hint_region: 'UF, estado ou província, se aplicável.',
      suggest_hint_release: 'Nome do álbum, EP, demo ou split lançado em formato físico (CD, K7, Vinil).',
      suggest_err_release: 'Informe o título do material físico lançado pela banda.',
      suggest_hint_url: 'Informe a URL completa (iniciando com https:// ou http://) — Bandcamp, YouTube, Spotify, etc.',
      suggest_err_url: 'Informe uma URL válida iniciando com https:// ou http://.',
      suggest_homonym_confirm: 'Confirmo que se trata de outra banda diferente com o mesmo nome neste mesmo país.',
      suggest_homonym_label: 'Esclarecimento de Homônimo (obrigatório quando houver conflito)',
      suggest_homonym_hint: 'Informe cidade/estado, ano de formação, subgênero ou link do Metal Archives/Bandcamp que diferencie as bandas (15 a 500 caracteres).',
      suggest_empty_list: 'Nenhuma horda aprovada no radar público no momento. Envie sua indicação acima para análise da curadoria.',
      suggest_card_release: 'Material físico:',
      suggest_listen_btn: 'Ouvir Horda',
      edition_zoom_hint: 'Ampliar',
      edition_meta_month: 'Mês de Lançamento',
      edition_meta_year: 'Ano de Lançamento',
      edition_meta_existence: 'Ano da Revista',
      edition_meta_pages: 'Páginas',
      edition_price_label: 'Valor da Edição Impressa',
      edition_cta_subscribe: 'Assinar o Zine',
      edition_share_label: 'Compartilhar edição:',
      edition_copy_link: 'Copiar link',
      edition_desc_tag: 'CONTEÚDO DA EDIÇÃO',
      edition_desc_title: 'Descrição & Entrevistas',
      edition_interviews_title: 'Entidades Entrevistadas',
      edition_interview_listen: 'Ouvir banda',
      edition_extras_title: 'Demais Conteúdos Presentes',
      edition_specs_tag: 'FICHA TÉCNICA',
      edition_specs_title: 'Especificações do Zine',
      edition_specs_note: 'Publicação 100% independente, impressa fisicamente em papel, enviada protegida contra dobras e umidade.',
      edition_video_tag: 'FOLHEANDO O ZINE • YOUTUBE',
      edition_video_title: 'Apresentação em Vídeo da Edição #58',
      edition_video_watch_yt: 'Abrir no YouTube',
      edition_nav_prev: 'Edição Anterior',
      edition_nav_catalog: 'Coleção Completa',
      edition_nav_next: 'Próxima Edição',
      band_search_tag: 'ARQUIVO DE ENTREVISTAS',
      band_search_title: 'Essa Banda Já Passou pelo Zine?',
      band_search_sub: 'Confira se a banda que tu gostaria de ler uma entrevista já foi entrevistada em alguma de nossas edições em algum momento',
      band_search_label: 'Nome da banda',
      band_search_placeholder: 'Ex: Diabolizer, Vulcão, Grave Miasma...',
      band_search_btn: 'Pesquisar',
      entry_gate_question: 'Antes de continuarmos, você é cristão, judeu ou muçulmano?',
      entry_gate_yes: 'SIM',
      entry_gate_no: 'NÃO',
      entry_gate_denied: 'Lamento, mas este conteúdo não foi feito para você!'
    },

    en: {
      site_tagline: 'Extreme Metal Printed Zine • Since 2008',
      nav_home: 'Home',
      nav_history: 'History',
      nav_archive: 'Editions & Shop',
      nav_news: 'News Feed',
      nav_events: 'Events',
      nav_subscription: 'Subscription',
      nav_allies: 'Allies',
      cart_title: 'Death Cart',
      cart_empty: 'Your coffin is empty. No zines summoned.',
      cart_total: 'Total Sacrificed:',
      cart_btn_add: 'Buy Print Copy',
      cart_btn_added: 'Added to Cart!',
      cart_sold_out: 'Sold Out',
      cart_checkout_paypal: 'Checkout with PayPal',
      hero_title: 'Armamento Bélico Zine',
      hero_manifesto: 'The most uncompromising printed underground zine from South America. Devoted since 2008 to documenting the filth, blood, and chaos of Death Metal, Black Metal, Grindcore and Doom without corporate compromise.',
      hero_cta_buy: 'Get Current Issue',
      hero_cta_archive: 'Explore Full Collection',
      hero_follow_us: 'Follow us:',
      section_editions_title: 'Available Recent Releases',
      section_editions_sub: 'Limited print runs • Nothing digital, print only',
      section_editions_all: 'Check All Editions',
      youtube_title: 'Armamento Bélico Official YouTube Channel',
      youtube_desc: 'Presentations of released editions, commentary on various materials, and sounds from the interviewed bands.',
      youtube_btn: 'Subscribe on YouTube',
      news_section_title: 'Latest Underground Broadcasts',
      news_section_sub: 'Reviews, label press dispatches and exclusive declarations',
      news_feed_tag: 'DISPATCHES FROM THE DARK',
      news_read_all: 'View All News',
      news_read_more: 'Read Full Article ☠',
      news_back_feed: '← Back to News Feed',
      news_meta_by: 'By:',
      news_meta_category: 'Category:',
      news_search_label: 'Search news',
      news_search_placeholder: 'Search by band, title, category or tag...',
      news_search_btn: 'Search',
      news_clear_filters: 'Clear filters',
      news_empty_title: 'No news articles found',
      news_empty_text: 'There are no published dispatches matching your current filters.',
      news_page_prev: '← Previous',
      news_page_next: 'Next →',
      news_page_label: 'Page',
      footer_cult: 'Since 2008 - ' + new Date().getFullYear() + ' • Armamento Bélico Zine • Total Underground Worship',
      footer_dev_prefix: 'Developed with devotion and hatred by',
      footer_dev_suffix: 'Pure infernal metal.',
      footer_privacy: 'Privacy & Cookies',
      archive_title: 'The Catacomb Archive - Complete Issues',
      archive_sub: 'Historical chronicle of ' + ANOS_DE_ATIVIDADE + ' years of printed physical destruction',
      archive_filter_all: 'All Issues',
      archive_filter_stock: 'In Stock Only',
      archive_filter_sold: 'Sold Out',
      archive_filter_year_label: 'Filter by zine year',
      archive_filter_year_all: 'All Years',
      archive_pagination_nav: 'Issues pagination',
      archive_page_prev: '← Previous',
      archive_page_next: 'Next →',
      archive_clear_filters: 'Clear filters',
      subscription_title: 'Armamento Bélico Subscriptions',
      subscription_sub: 'Subscriptions are currently available only for the Brazilian Portuguese editions.',
      subscription_warning: 'Not yet available for this language. Subscriptions are currently only available for editions in Brazilian Portuguese.',
      history_title: 'The History of Armamento Bélico',
      history_sub: 'Decades of resistance and worship of the old traditions of physical media',
      history_logos_tag: 'PROFANE IDENTITY',
      history_logos_title: 'Evolution of Armamento Bélico Logos',
      history_logos_sub: 'Every emblem used by the fanzine, the issues released with each, and their active time periods',
      history_logo_period_label: 'Active period:',
      history_logo_issues_label: 'Issues released:',
      allies_title: 'Alliances & Underground Pacts',
      allies_sub: 'Comrades, labels, and sister zines sustaining the real underground flame',
      allies_intro: 'Armamento Bélico holds no spurious commercial partnerships with mainstream media corporations. Every ally listed below shares the same oath: devotion to physical formats, loyal uncompromising support for bands, and total rejection of underground sterilization.',
      allies_visit_btn: 'Visit Crypt ↗',
      allies_empty: 'No allies registered at the moment.',
      privacy_title: 'Privacy & Cookie Manifesto',
      privacy_sub: 'Strict non-commercial ethics and total respect for underground headbangers',
      cta_tag: 'CONTINUOUS SUPPORT PACT',
      cta_mini_tag: 'LIMITED PHYSICAL PRINT RUNS',
      cta_title: 'Subscribe to Armamento Bélico Zine',
      cta_desc: 'Join the physical Death Metal underground cult. Guarantee your copies directly from the press delivered to your catacomb.',
      cta_price_period: '/ month (Annual Plan • Pix)',
      cta_guarantee: '12-month single plan (R$ 20/mo via recurring Pix or R$ 22/mo via credit card). Brazilian Portuguese editions only.',
      cta_feat_1_b: '4 Issues a Year:',
      cta_feat_1_t: '12-month subscription with 4 issues delivered: 1 issue every 3 months of payment.',
      cta_feat_2_b: 'Pix or Credit Card:',
      cta_feat_2_t: 'R$ 20.00/mo via recurring Pix or R$ 22.00/mo via credit card (to cover fees).',
      cta_feat_3_b: 'Correios Shipping:',
      cta_feat_3_t: 'Shipped after each 3-month paid cycle is completed and the corresponding issue is released.',
      cta_feat_4_b: 'Gifts Included:',
      cta_feat_4_t: 'Includes gifts, which vary according to availability for each shipment.',
      cta_btn: 'Subscribe Now • R$ 20.00/mo',
      cta_btn_wa: 'Chat with Editor via WhatsApp',
      cta_art_caption: 'Baphomet approves: profane knowledge and extreme metal ink in demonic claws.',
      events_tag: 'UNDERGROUND AGENDA',
      events_title: 'Extreme Metal Events',
      events_subtitle: 'Underground gigs, festivals and rituals. Upcoming events appear first and automatically switch to "Already happened" the day after.',
      events_rules_title: 'Mandatory Rules for Event Submission',
      events_filter_state_label: 'Filter by State (UF):',
      events_filter_all_states: 'All States',
      events_filter_status_label: 'Status:',
      events_cta_submit: 'Submit Event',
      events_form_title: 'Submit New Event',
      events_form_subtitle: 'Fill in all fields below. After submission, the event awaits manual editor approval before appearing on the agenda.',
      nav_suggest: 'Suggest a Horde',
      suggest_tag: 'UNDERGROUND CURATION',
      suggest_title: 'Suggest a Horde',
      suggest_subtitle: 'Know an Extreme Metal band with a physical release that deserves to be interviewed in Armamento Bélico Zine? Submit your suggestion below.',
      suggest_rules_tag: 'ZINE CRITERIA',
      suggest_rules_title: 'Guidelines for Band Suggestions',
      suggest_form_tag: 'INTERVIEW SUGGESTION',
      suggest_form_title: 'Band Suggestion Form',
      suggest_form_subtitle: 'Provide the band details, physical release title, and a listening link.',
      suggest_field_name: 'Band Name',
      suggest_field_country: 'Country',
      suggest_field_region: 'State / Region (optional)',
      suggest_field_release: 'Physical Release Title',
      suggest_field_url: 'Link to Listen Online',
      suggest_submit_btn: 'Submit Suggestion',
      suggest_list_tag: 'SUGGESTIONS LOG',
      suggest_list_title: 'Already Suggested Hordes',
      suggest_rule_1_title: 'Physical Release:',
      suggest_rule_1_text: 'We prioritize hordes with at least one physical release (CD, Tape, Vinyl or physical Split/Demo).',
      suggest_rule_2_title: 'Extreme Sound:',
      suggest_rule_2_text: 'Death Metal, Black Metal, Grindcore, Doom, Thrash/Crossover and underground styles with no commercial ties or Christian lyrics.',
      suggest_rule_3_title: 'No Duplicates:',
      suggest_rule_3_text: 'The system automatically checks whether the band was already interviewed in a published issue or is already on the radar.',
      suggest_hint_name: 'Enter the official horde name (minimum 2 characters).',
      suggest_err_name: 'Enter the band name (minimum 2 characters).',
      suggest_hint_country: 'Band country of origin (used for duplicate detection).',
      suggest_err_country: 'Enter the band country of origin.',
      suggest_hint_region: 'State or province, if applicable.',
      suggest_hint_release: 'Name of the album, EP, demo or split released in physical format (CD, Tape, Vinyl).',
      suggest_err_release: 'Enter the title of the physical release.',
      suggest_hint_url: 'Enter the full URL (starting with https:// or http://) — Bandcamp, YouTube, Spotify, etc.',
      suggest_err_url: 'Enter a valid URL starting with https:// or http://.',
      suggest_homonym_confirm: 'I confirm this is a different band sharing the same name in the same country.',
      suggest_homonym_label: 'Homonym Clarification (required when a conflict is detected)',
      suggest_homonym_hint: 'Provide city/state, year formed, subgenre or Metal Archives/Bandcamp link distinguishing the bands (15 to 500 characters).',
      suggest_empty_list: 'No hordes approved on the public radar yet. Submit your suggestion above for curation review.',
      suggest_card_release: 'Physical release:',
      suggest_listen_btn: 'Listen to Horde',
      edition_zoom_hint: 'Zoom',
      edition_meta_month: 'Release Month',
      edition_meta_year: 'Release Year',
      edition_meta_existence: 'Zine Year',
      edition_meta_pages: 'Pages',
      edition_price_label: 'Print Edition Price',
      edition_cta_subscribe: 'Subscribe to Zine',
      edition_share_label: 'Share this issue:',
      edition_copy_link: 'Copy link',
      edition_desc_tag: 'ISSUE CONTENTS',
      edition_desc_title: 'Description & Interviews',
      edition_interviews_title: 'Interviewed Entities',
      edition_interview_listen: 'Listen to band',
      edition_extras_title: 'Additional Contents',
      edition_specs_tag: 'TECHNICAL SPECS',
      edition_specs_title: 'Zine Specifications',
      edition_specs_note: '100% independent physical print zine, carefully packed to protect against bends and moisture.',
      edition_video_tag: 'FLIP-THROUGH • YOUTUBE',
      edition_video_title: 'Issue #58 Video Showcase',
      edition_video_watch_yt: 'Watch on YouTube',
      edition_nav_prev: 'Previous Issue',
      edition_nav_catalog: 'Full Collection',
      edition_nav_next: 'Next Issue',
      band_search_tag: 'INTERVIEW ARCHIVE',
      band_search_title: 'Has This Band Been Featured?',
      band_search_sub: 'Check if the band you would like to read an interview with has ever been interviewed in any of our issues',
      band_search_label: 'Band name',
      band_search_placeholder: 'Ex: Diabolizer, Grave Miasma...',
      band_search_btn: 'Search',
      entry_gate_question: 'Before we continue, are you Christian, Jewish, or Muslim?',
      entry_gate_yes: 'YES',
      entry_gate_no: 'NO',
      entry_gate_denied: 'Sorry, but this content was not made for you!'
    }
  };

  // --- GERENCIAMENTO DE ESTADO (LOCALSTORAGE) ---
  const defaultAddress = {
    fullName: '',
    country: '',
    zip: '',
    street: '',
    number: '',
    complement: '',
    neighborhood: '',
    city: '',
    state: ''
  };
  let savedAddress = defaultAddress;
  try {
    const parsed = JSON.parse(localStorage.getItem('ab_checkout_address_v2') || 'null');
    if (parsed && typeof parsed === 'object') {
      savedAddress = { ...defaultAddress, ...parsed };
    }
  } catch (_) {}

  // Configurações padrão da loja (sobrescritas por #store-config-data injetado pelo backend)
  const DEFAULT_STORE_CONFIG = {
    shipping: {
      'R$': { baseFee: 13.00, additionalFee: 2.00 },
      '€': { baseFee: 10.00, additionalFee: 3.00 }
    },
    whatsappNumber: '5527981076157',
    paypal: {
      email: 'revistadeathmetal@hotmail.com',
      feePercent: 0.064,
      fixedFeeEur: 0.35
    }
  };

  function loadStoreConfig() {
    const scriptEl = document.getElementById('store-config-data');
    if (!scriptEl) return DEFAULT_STORE_CONFIG;
    try {
      const parsed = JSON.parse(scriptEl.textContent || 'null');
      if (!parsed || typeof parsed !== 'object') return DEFAULT_STORE_CONFIG;
      return {
        shipping: {
          'R$': {
            baseFee: Number(parsed.shipping?.['R$']?.baseFee ?? DEFAULT_STORE_CONFIG.shipping['R$'].baseFee),
            additionalFee: Number(parsed.shipping?.['R$']?.additionalFee ?? DEFAULT_STORE_CONFIG.shipping['R$'].additionalFee)
          },
          '€': {
            baseFee: Number(parsed.shipping?.['€']?.baseFee ?? DEFAULT_STORE_CONFIG.shipping['€'].baseFee),
            additionalFee: Number(parsed.shipping?.['€']?.additionalFee ?? DEFAULT_STORE_CONFIG.shipping['€'].additionalFee)
          }
        },
        whatsappNumber: String(parsed.whatsappNumber || DEFAULT_STORE_CONFIG.whatsappNumber),
        paypal: {
          email: String(parsed.paypal?.email || DEFAULT_STORE_CONFIG.paypal.email),
          feePercent: Number(parsed.paypal?.feePercent ?? DEFAULT_STORE_CONFIG.paypal.feePercent),
          fixedFeeEur: Number(parsed.paypal?.fixedFeeEur ?? DEFAULT_STORE_CONFIG.paypal.fixedFeeEur)
        }
      };
    } catch (_) {
      return DEFAULT_STORE_CONFIG;
    }
  }

  let STORE_CONFIG = DEFAULT_STORE_CONFIG;
  let cachedCatalogData = undefined;

  function getCatalogData() {
    if (cachedCatalogData !== undefined) return cachedCatalogData;
    const scriptEl = document.getElementById('catalog-page-data');
    if (!scriptEl) {
      cachedCatalogData = { pt: [], en: [] };
      return cachedCatalogData;
    }
    try {
      const parsed = JSON.parse(scriptEl.textContent || 'null');
      cachedCatalogData = {
        pt: Array.isArray(parsed?.pt) ? parsed.pt : [],
        en: Array.isArray(parsed?.en) ? parsed.en : []
      };
    } catch (_) {
      cachedCatalogData = { pt: [], en: [] };
    }
    return cachedCatalogData;
  }

  function sanitizeSavedCart(rawCart) {
    if (!Array.isArray(rawCart)) return [];
    const validItems = rawCart.filter(
      item =>
        item &&
        typeof item === 'object' &&
        (item.currency === 'R$' || item.currency === '€') &&
        Number(item.quantity) > 0
    );
    if (validItems.length === 0) return [];
    const firstCurrency = validItems[0].currency;
    return validItems.filter(item => item.currency === firstCurrency);
  }

  let initialCart = [];
  try {
    const parsedCart = JSON.parse(localStorage.getItem('ab_cart') || '[]');
    initialCart = sanitizeSavedCart(parsedCart);
    if (Array.isArray(parsedCart) && parsedCart.length !== initialCart.length) {
      localStorage.setItem('ab_cart', JSON.stringify(initialCart));
    }
  } catch (_) {
    initialCart = [];
  }

  function safeStorageGet(key) {
    try {
      return localStorage.getItem(key);
    } catch (_err) {
      return null;
    }
  }

  const STATE = {
    lang: safeStorageGet('ab_lang') || 'pt',
    cart: initialCart,
    checkoutAddress: savedAddress,
    isReturningCustomer: safeStorageGet('ab_returning_customer') === 'true',
    paymentMethod: safeStorageGet('ab_payment_method') === 'card' ? 'card' : 'pix',
    pendingOrderConfirmation: safeStorageGet('ab_pending_order_confirmation') === 'true',
    showOrderThankYou: false,
    whatsappNumber: DEFAULT_STORE_CONFIG.whatsappNumber,
    paypalBusinessEmail: DEFAULT_STORE_CONFIG.paypal.email
  };

  let pendingCartReplacementProduct = null;
  let pendingPayPalCheckoutUrl = null;

  let cachedServerEditionData = undefined;
  function getServerEditionData() {
    if (cachedServerEditionData !== undefined) return cachedServerEditionData;
    const scriptEl = document.getElementById('edition-page-data');
    if (!scriptEl) {
      cachedServerEditionData = null;
      return null;
    }
    try {
      cachedServerEditionData = JSON.parse(scriptEl.textContent || 'null');
    } catch (_) {
      cachedServerEditionData = null;
    }
    return cachedServerEditionData;
  }

  function updateSingleLangNotice(serverEdition, uiLang) {
    const notice = document.getElementById('edition-single-lang-notice');
    const noticeText = document.getElementById('edition-single-lang-notice-text');
    if (!notice || !noticeText || !serverEdition) return;

    if (uiLang !== serverEdition.editionLang && !serverEdition.alternateLangUrl) {
      const onlyPt = serverEdition.editionLang === 'pt';
      if (uiLang === 'en') {
        noticeText.textContent = onlyPt
          ? `This physical issue (#${serverEdition.editionNumber}) was published exclusively in Brazilian Portuguese. Interface labels have been switched to English, while the issue content remains in its original Portuguese edition.`
          : `This physical issue (#${serverEdition.editionNumber}) was published exclusively in English.`;
      } else {
        noticeText.textContent = onlyPt
          ? `Esta edição física (#${serverEdition.editionNumber}) foi publicada exclusivamente em Português.`
          : `Esta edição física (#${serverEdition.editionNumber}) foi publicada exclusivamente em Inglês. Os rótulos da interface foram ajustados para Português, mantendo o conteúdo original da edição impressa em Inglês.`;
      }
      notice.hidden = false;
    } else {
      notice.hidden = true;
    }
  }

  // Salvar idioma
  function setLanguage(lang) {
    if (lang !== 'pt' && lang !== 'en') lang = 'pt';

    const serverEdition = getServerEditionData();
    if (serverEdition) {
      if (lang !== serverEdition.editionLang && serverEdition.alternateLangUrl) {
        localStorage.setItem('ab_lang', lang);
        window.location.href = serverEdition.alternateLangUrl;
        return;
      }
      STATE.lang = lang;
      localStorage.setItem('ab_lang', lang);
      applyLanguage(lang);
      updateSingleLangNotice(serverEdition, lang);
      renderCart();
      updateSubscriptionNavVisibility();
      return;
    }

    STATE.lang = lang;
    localStorage.setItem('ab_lang', lang);
    ARCHIVE_STATE.page = 1;
    applyLanguage(lang);
    renderCart(); // Recalcula botões do carrinho
    renderProducts(); // Atualiza produtos da página conforme idioma
    renderBandInterviewSearchState(); // Atualiza resultado da busca de entrevistas (se ativo)
    renderEditionDetailPage(); // Atualiza template da página da edição (se ativa)
    updateSubscriptionNavVisibility(); // Regra do menu assinatura
  }

  function getLanguage() {
    return STATE.lang;
  }

  // Salvar carrinho
  function saveCart() {
    localStorage.setItem('ab_cart', JSON.stringify(STATE.cart));
    if (STATE.cart.length === 0 && STATE.pendingOrderConfirmation) {
      setPendingOrderConfirmation(false);
    }
    updateCartCountBadge();
    renderCart();
  }

  function setPendingOrderConfirmation(pending) {
    STATE.pendingOrderConfirmation = Boolean(pending);
    if (STATE.pendingOrderConfirmation) {
      localStorage.setItem('ab_pending_order_confirmation', 'true');
    } else {
      localStorage.removeItem('ab_pending_order_confirmation');
    }
  }

  function confirmOrderSuccess() {
    STATE.cart = [];
    STATE.pendingOrderConfirmation = false;
    localStorage.removeItem('ab_pending_order_confirmation');
    STATE.showOrderThankYou = true;
    saveCart();
    showToast(
      STATE.lang === 'pt'
        ? 'Obrigado pelo seu pedido! Carrinho limpo.'
        : 'Thank you for your order! Cart cleared.'
    );
  }

  function dismissOrderConfirmation() {
    setPendingOrderConfirmation(false);
    renderCart();
  }

  let interviewSearchState = {
    query: '',
    status: 'idle', // 'idle' | 'loading' | 'results' | 'empty' | 'minlength' | 'error'
    results: []
  };

  function findProductById(productId) {
    const catalogData = getCatalogData();
    const allProducts = [...(catalogData.pt || []), ...(catalogData.en || [])];
    let product = allProducts.find(p => p.id === productId);
    if (!product && interviewSearchState.results.length > 0) {
      const match = interviewSearchState.results.find(item => item && item.edicao && item.edicao.id === productId);
      if (match) product = match.edicao;
    }
    if (!product && editionPageState.edition && editionPageState.edition.id === productId) {
      product = editionPageState.edition;
    }
    return product || null;
  }

  function pushProductToCart(product) {
    const existingIndex = STATE.cart.findIndex(item => item.id === product.id);
    if (existingIndex > -1) {
      STATE.cart[existingIndex].quantity += 1;
    } else {
      STATE.cart.push({
        id: product.id,
        title: product.title,
        price: Number(product.price || 0),
        currency: product.currency,
        cover: product.cover,
        quantity: 1,
        lang: product.editionLang || (product.currency === '€' ? 'en' : 'pt')
      });
    }

    STATE.showOrderThankYou = false;
    if (STATE.pendingOrderConfirmation) {
      setPendingOrderConfirmation(false);
    }

    saveCart();
    openCartDrawer();
    showToast(STATE.lang === 'pt' ? `"${product.title}" adicionado ao caixão!` : `"${product.title}" added to cart!`);
  }

  function openCurrencyConflictDialog(product) {
    const dialog = document.getElementById('cart-currency-conflict-dialog');
    const titleEl = document.getElementById('cart-conflict-title');
    const msgEl = document.getElementById('cart-conflict-message');
    const cancelBtn = document.getElementById('cart-conflict-cancel-btn');
    const replaceBtn = document.getElementById('cart-conflict-replace-btn');

    const currentCurrency = STATE.cart[0]?.currency || 'R$';
    const isPtUi = STATE.lang === 'pt';

    if (!dialog || typeof dialog.showModal !== 'function') {
      showToast(
        isPtUi
          ? `Finalize ou limpe seu carrinho em ${currentCurrency} antes de adicionar edições em ${product.currency}.`
          : `Finish or clear your ${currentCurrency} cart before adding ${product.currency} issues.`
      );
      return;
    }

    pendingCartReplacementProduct = product;

    if (titleEl) {
      titleEl.textContent = isPtUi ? 'Moedas Diferentes no Carrinho' : 'Different Currencies in Cart';
    }
    if (msgEl) {
      msgEl.textContent = isPtUi
        ? `Seu Necrocarrinho atual possui itens em ${currentCurrency}. Pedidos em R$ (Brasil • Correios/WhatsApp) e pedidos em € (Internacional • Airmail/PayPal) são fechados separadamente. Deseja substituir o carrinho atual por "${product.title}" (${product.currency})?`
        : `Your Death Cart currently holds ${currentCurrency} items. Orders in R$ (Brazil • Correios/WhatsApp) and € (International • Airmail/PayPal) must be checked out separately. Replace your current cart with "${product.title}" (${product.currency})?`;
    }
    if (cancelBtn) {
      cancelBtn.textContent = isPtUi ? 'Manter carrinho atual' : 'Keep current cart';
    }
    if (replaceBtn) {
      replaceBtn.textContent = isPtUi ? 'Substituir carrinho' : 'Replace cart';
    }

    dialog.showModal();
  }

  function addToCart(productId) {
    const currentLang = STATE.lang;
    const product = findProductById(productId);

    if (!product || !product.inStock) {
      showToast(currentLang === 'pt' ? 'Item esgotado ou indisponível!' : 'Item is sold out!');
      return;
    }

    if (product.currency !== 'R$' && product.currency !== '€') {
      showToast(currentLang === 'pt' ? 'Moeda inválida para esta edição.' : 'Invalid currency for this issue.');
      return;
    }

    if (STATE.cart.length > 0 && STATE.cart[0].currency !== product.currency) {
      openCurrencyConflictDialog(product);
      return;
    }

    pushProductToCart(product);
  }

  function removeFromCart(productId) {
    STATE.cart = STATE.cart.filter(item => item.id !== productId);
    STATE.showOrderThankYou = false;
    if (STATE.pendingOrderConfirmation) {
      setPendingOrderConfirmation(false);
    }

    saveCart();
  }

  function updateQuantity(productId, delta) {
    const item = STATE.cart.find(i => i.id === productId);
    if (item) {
      item.quantity += delta;
      if (item.quantity <= 0) {
        removeFromCart(productId);
      } else {
        STATE.showOrderThankYou = false;
        if (STATE.pendingOrderConfirmation) {
          setPendingOrderConfirmation(false);
        }

        saveCart();
      }
    }
  }

  function getCartItemCount() {
    return STATE.cart.reduce((sum, item) => sum + item.quantity, 0);
  }

  function getCartSubtotal() {
    return STATE.cart.reduce((total, item) => total + (item.price * item.quantity), 0);
  }

  function calculateShipping(itemCount, currency) {
    if (!itemCount || itemCount <= 0) return 0;
    const rule = STORE_CONFIG.shipping[currency] || STORE_CONFIG.shipping['R$'];
    return Number((rule.baseFee + ((itemCount - 1) * rule.additionalFee)).toFixed(2));
  }

  function roundHalfUp2(value) {
    return Math.round((Number(value || 0) + Number.EPSILON) * 100) / 100;
  }

  function calculatePayPalEurSummary(baseAmountEur) {
    const base = roundHalfUp2(baseAmountEur);
    if (base <= 0) {
      return { base: 0, fee: 0, total: 0 };
    }
    const pct = Number(STORE_CONFIG.paypal?.feePercent ?? 0.064);
    const fixed = Number(STORE_CONFIG.paypal?.fixedFeeEur ?? 0.35);
    const divisor = 1 - pct;
    const total = divisor > 0 ? roundHalfUp2((base + fixed) / divisor) : base;
    const fee = roundHalfUp2(total - base);
    return { base, fee, total };
  }

  function getCartTotal() {
    if (STATE.cart.length === 0) return 0;
    const currency = STATE.cart[0].currency;
    const base = getCartSubtotal() + calculateShipping(getCartItemCount(), currency);
    if (currency === '€') {
      return calculatePayPalEurSummary(base).total;
    }
    return roundHalfUp2(base);
  }

  function formatCurrency(value, currency) {
    const num = Number(value || 0);
    if (currency === 'R$') {
      return `R$ ${num.toFixed(2).replace('.', ',')}`;
    }
    if (currency === '€') {
      return STATE.lang === 'pt'
        ? `€ ${num.toFixed(2).replace('.', ',')}`
        : `€ ${num.toFixed(2)}`;
    }
    return `${currency || '€'} ${num.toFixed(2)}`;
  }

  function updateCartCountBadge() {
    const badge = document.getElementById('cart-count-badge');
    if (badge) {
      badge.textContent = getCartItemCount();
    }
  }

  // --- APLICAÇÃO DE IDIOMA NA UI (I18N) ---
  function applyLanguage(lang) {
    document.documentElement.lang = lang;
    const t = TRANSLATIONS[lang];

    // Atualiza botões de idioma no cabeçalho
    document.querySelectorAll('.lang-btn').forEach(btn => {
      if (btn.getAttribute('data-lang') === lang) {
        btn.classList.add('active');
      } else {
        btn.classList.remove('active');
      }
    });

    // Atualiza todos os elementos marcados com data-i18n
    document.querySelectorAll('[data-i18n]').forEach(el => {
      const key = el.getAttribute('data-i18n');
      if (t[key]) {
        el.textContent = t[key];
      }
    });

    // Atualiza placeholders
    document.querySelectorAll('[data-i18n-placeholder]').forEach(el => {
      const key = el.getAttribute('data-i18n-placeholder');
      if (t[key]) {
        el.placeholder = t[key];
      }
    });

    // Atualiza textos dinâmicos bilíngues (notícias, datas, legendas e selos)
    document.querySelectorAll('[data-text-pt], [data-text-en]').forEach(el => {
      const value = lang === 'en'
        ? (el.getAttribute('data-text-en') || el.getAttribute('data-text-pt'))
        : (el.getAttribute('data-text-pt') || el.getAttribute('data-text-en'));
      if (value !== null) {
        el.textContent = value;
      }
    });

    // Atualiza links dinâmicos bilíngues (apenas caminhos relativos internos ou âncoras)
    document.querySelectorAll('[data-href-pt], [data-href-en]').forEach(el => {
      const href = lang === 'en'
        ? (el.getAttribute('data-href-en') || el.getAttribute('data-href-pt'))
        : (el.getAttribute('data-href-pt') || el.getAttribute('data-href-en'));
      if (href && ((href.startsWith('/') && !href.startsWith('//')) || href.startsWith('#'))) {
        el.setAttribute('href', href);
      }
    });

    // Alterna corpo da matéria (.lang-content-pt / .lang-content-en), aviso somente PT e card CTA
    const newsArticle = document.querySelector('.news-single-article');
    if (newsArticle) {
      const ptBlock = newsArticle.querySelector('.lang-content-pt');
      const enBlock = newsArticle.querySelector('.lang-content-en');
      const ptOnlyNotice = document.getElementById('news-pt-only-notice');
      const hasEnContent = Boolean(enBlock && enBlock.textContent.trim().length > 0);

      if (lang === 'en' && hasEnContent) {
        if (ptBlock) ptBlock.style.display = 'none';
        enBlock.style.display = '';
        if (ptOnlyNotice) ptOnlyNotice.hidden = true;
      } else {
        if (ptBlock) ptBlock.style.display = '';
        if (enBlock) enBlock.style.display = 'none';
        if (ptOnlyNotice) ptOnlyNotice.hidden = lang !== 'en';
      }

      const ctaPt = newsArticle.querySelector('.news-cta-lang-pt');
      const ctaEn = newsArticle.querySelector('.news-cta-lang-en');
      if (lang === 'en' && ctaEn) {
        if (ctaPt) ctaPt.style.display = 'none';
        ctaEn.style.display = '';
      } else if (ctaPt) {
        ctaPt.style.display = '';
        if (ctaEn) ctaEn.style.display = 'none';
      }
    }

    // Atualiza seletor de navegação da assinatura (Regra estrita)
    updateSubscriptionNavVisibility();

    // Reavalia se o menu cabe em linha única após mudança de idioma/itens
    if (typeof syncResponsiveNavLayout === 'function') {
      syncResponsiveNavLayout(true);
    }
  }

  // REGRA DO MENU E HOME: Assinatura só deve estar visível quando o idioma ativo for Português
  function updateSubscriptionNavVisibility() {
    const subNavItems = document.querySelectorAll('.nav-assinatura');
    subNavItems.forEach(item => {
      if (STATE.lang === 'pt') {
        item.classList.remove('hidden');
        item.style.display = '';
      } else {
        item.classList.add('hidden');
        item.style.display = 'none';
      }
    });

    document.querySelectorAll('#cta-assinatura, #cta-assinatura-arquivo').forEach(cta => {
      cta.hidden = STATE.lang !== 'pt';
      cta.style.display = STATE.lang === 'pt' ? '' : 'none';
    });

    // Se estiver na página de assinatura e mudar para EN, exibe container de aviso
    const subNotice = document.getElementById('sub-intl-notice');
    const subContent = document.getElementById('subscription-content');
    if (subNotice) {
      const isEn = STATE.lang === 'en';
      subNotice.style.display = isEn ? 'block' : 'none';
      if (subContent) subContent.hidden = isEn;
    }
  }

  const ARCHIVE_ITEMS_PER_PAGE = 12;
  const ARCHIVE_ALLOWED_STOCK_FILTERS = new Set(['all', 'instock', 'soldout']);
  const ARCHIVE_STATE = {
    stock: 'all',
    year: 'all',
    page: 1
  };

  function parseMagazineYear(rawValue) {
    if (rawValue === null || rawValue === undefined) return null;
    const trimmed = String(rawValue).trim();
    if (!trimmed) return null;
    const match = trimmed.match(/\d+/);
    if (match) {
      const num = Number.parseInt(match[0], 10);
      if (Number.isFinite(num) && num > 0) {
        return { key: String(num), num, raw: trimmed };
      }
    }
    return { key: `raw:${trimmed.toLowerCase()}`, num: null, raw: trimmed };
  }

  function formatMagazineYearLabel(entry, lang) {
    if (!entry) return '';
    if (typeof entry.num === 'number' && Number.isFinite(entry.num)) {
      const padded = String(entry.num).padStart(2, '0');
      return lang === 'en' ? `Year ${padded}` : `Ano ${padded}`;
    }
    return entry.raw || '';
  }

  function buildMagazineYearOptions(items, lang) {
    const byKey = new Map();
    (Array.isArray(items) ? items : []).forEach(item => {
      const parsed = parseMagazineYear(item?.magazineYear);
      if (parsed && !byKey.has(parsed.key)) {
        byKey.set(parsed.key, parsed);
      }
    });

    const locale = lang === 'en' ? 'en' : 'pt-BR';
    return Array.from(byKey.values())
      .sort((a, b) => {
        const aIsNum = typeof a.num === 'number';
        const bIsNum = typeof b.num === 'number';
        if (aIsNum && bIsNum) return b.num - a.num;
        if (aIsNum !== bIsNum) return aIsNum ? -1 : 1;
        return a.raw.localeCompare(b.raw, locale);
      })
      .map(entry => ({
        value: entry.key,
        label: formatMagazineYearLabel(entry, lang),
        num: entry.num
      }));
  }

  function filterArchiveItems(items, stockFilter, yearKey) {
    const safeStock = ARCHIVE_ALLOWED_STOCK_FILTERS.has(stockFilter) ? stockFilter : 'all';
    const safeYear = yearKey && yearKey !== 'all' ? String(yearKey) : 'all';
    return (Array.isArray(items) ? items : []).filter(item => {
      const isSoldOut = !item.inStock || item.stockStatus === 'soldout';
      if (safeStock === 'instock' && isSoldOut) return false;
      if (safeStock === 'soldout' && !isSoldOut) return false;
      if (safeYear !== 'all') {
        const parsed = parseMagazineYear(item.magazineYear);
        if (!parsed || parsed.key !== safeYear) return false;
      }
      return true;
    });
  }

  function paginateArchiveItems(items, requestedPage, pageSize = ARCHIVE_ITEMS_PER_PAGE) {
    const safeItems = Array.isArray(items) ? items : [];
    const safePageSize = Number.isInteger(pageSize) && pageSize > 0 ? pageSize : ARCHIVE_ITEMS_PER_PAGE;
    const totalItems = safeItems.length;
    const totalPages = Math.max(1, Math.ceil(totalItems / safePageSize));
    const parsedPage = Number.parseInt(requestedPage, 10);
    const currentPage = Number.isFinite(parsedPage) ? Math.min(Math.max(parsedPage, 1), totalPages) : 1;
    if (totalItems === 0) {
      return { items: [], totalItems: 0, totalPages: 1, currentPage: 1, startIndex: 0, endIndex: 0 };
    }
    const zeroStart = (currentPage - 1) * safePageSize;
    const slice = safeItems.slice(zeroStart, zeroStart + safePageSize);
    return {
      items: slice,
      totalItems,
      totalPages,
      currentPage,
      startIndex: zeroStart + 1,
      endIndex: zeroStart + slice.length
    };
  }

  function buildPaginationPages(currentPage, totalPages) {
    if (totalPages <= 7) {
      return Array.from({ length: totalPages }, (_, i) => i + 1);
    }
    if (currentPage <= 3) {
      return [1, 2, 3, 4, 'ellipsis', totalPages];
    }
    if (currentPage >= totalPages - 2) {
      return [1, 'ellipsis', totalPages - 3, totalPages - 2, totalPages - 1, totalPages];
    }
    return [1, 'ellipsis', currentPage - 1, currentPage, currentPage + 1, 'ellipsis', totalPages];
  }

  function parseArchiveQueryParams(search) {
    const params = new URLSearchParams(search || '');
    const rawStock = (params.get('estoque') || '').trim().toLowerCase();
    const stock = ARCHIVE_ALLOWED_STOCK_FILTERS.has(rawStock) ? rawStock : 'all';
    const rawYear = (params.get('ano') || '').trim();
    const year = rawYear ? rawYear : 'all';
    const rawPage = params.get('pagina');
    const parsedPage = rawPage !== null ? Number.parseInt(rawPage, 10) : 1;
    const page = Number.isFinite(parsedPage) && parsedPage >= 1 ? parsedPage : 1;
    return { stock, year, page };
  }

  function buildArchiveQueryString(currentSearch, state) {
    const params = new URLSearchParams(currentSearch || '');
    const safeStock = ARCHIVE_ALLOWED_STOCK_FILTERS.has(state?.stock) ? state.stock : 'all';
    const safeYear = state?.year && state.year !== 'all' ? String(state.year) : 'all';
    const parsedPage = Number.parseInt(state?.page, 10);
    const safePage = Number.isFinite(parsedPage) && parsedPage > 1 ? parsedPage : 1;

    if (safeStock === 'all') params.delete('estoque');
    else params.set('estoque', safeStock);

    if (safeYear === 'all') params.delete('ano');
    else params.set('ano', safeYear);

    if (safePage <= 1) params.delete('pagina');
    else params.set('pagina', String(safePage));

    const qs = params.toString();
    return qs ? `?${qs}` : '';
  }

  function syncArchiveUrl() {
    if (!window.history || typeof window.history.replaceState !== 'function') return;
    const nextSearch = buildArchiveQueryString(window.location.search, ARCHIVE_STATE);
    const nextUrl = `${window.location.pathname}${nextSearch}${window.location.hash || ''}`;
    window.history.replaceState(null, '', nextUrl);
  }

  function syncArchiveControls(yearOptions, currentLang) {
    const t = TRANSLATIONS[currentLang] || TRANSLATIONS.pt;
    document.querySelectorAll('.archive-filters .filter-btn').forEach(btn => {
      const isActive = (btn.getAttribute('data-filter') || 'all') === ARCHIVE_STATE.stock;
      btn.classList.toggle('active', isActive);
      btn.setAttribute('aria-pressed', String(isActive));
    });

    const yearSelect = document.getElementById('archive-year-filter');
    if (!yearSelect) return;

    const validValues = new Set(yearOptions.map(opt => opt.value));
    if (ARCHIVE_STATE.year !== 'all' && !validValues.has(ARCHIVE_STATE.year)) {
      ARCHIVE_STATE.year = 'all';
      ARCHIVE_STATE.page = 1;
    }

    yearSelect.innerHTML = '';
    const defaultOpt = document.createElement('option');
    defaultOpt.value = 'all';
    defaultOpt.textContent = t.archive_filter_year_all;
    yearSelect.appendChild(defaultOpt);

    yearOptions.forEach(opt => {
      const optionEl = document.createElement('option');
      optionEl.value = opt.value;
      optionEl.textContent = opt.label;
      yearSelect.appendChild(optionEl);
    });

    yearSelect.value = ARCHIVE_STATE.year;
    yearSelect.classList.toggle('is-filtered', ARCHIVE_STATE.year !== 'all');
  }

  function renderArchivePagination(paginationEl, pageInfo, currentLang) {
    if (!paginationEl) return;
    const t = TRANSLATIONS[currentLang] || TRANSLATIONS.pt;
    if (pageInfo.totalItems === 0) {
      paginationEl.hidden = true;
      paginationEl.innerHTML = '';
      return;
    }

    paginationEl.hidden = false;
    paginationEl.setAttribute('aria-label', t.archive_pagination_nav);

    const summaryText = pageInfo.totalPages > 1
      ? (currentLang === 'pt'
        ? `Exibindo ${pageInfo.startIndex}–${pageInfo.endIndex} de ${pageInfo.totalItems} edições`
        : `Showing ${pageInfo.startIndex}–${pageInfo.endIndex} of ${pageInfo.totalItems} issues`)
      : (currentLang === 'pt'
        ? `Exibindo ${pageInfo.totalItems} ${pageInfo.totalItems === 1 ? 'edição' : 'edições'}`
        : `Showing ${pageInfo.totalItems} ${pageInfo.totalItems === 1 ? 'issue' : 'issues'}`);

    let controlsHtml = '';
    if (pageInfo.totalPages > 1) {
      const isFirst = pageInfo.currentPage <= 1;
      const isLast = pageInfo.currentPage >= pageInfo.totalPages;
      const pages = buildPaginationPages(pageInfo.currentPage, pageInfo.totalPages);
      const basePath = (window.location && window.location.pathname) ? window.location.pathname : '/arquivo';
      const currentSearch = (window.location && window.location.search) ? window.location.search : '';
      const buildPageHref = (targetPage) => {
        const qs = buildArchiveQueryString(currentSearch, {
          stock: ARCHIVE_STATE.stock,
          year: ARCHIVE_STATE.year,
          page: targetPage
        });
        return `${basePath}${qs}`;
      };

      const pageButtonsHtml = pages.map(token => {
        if (token === 'ellipsis') {
          return '<span class="archive-page-ellipsis" aria-hidden="true">…</span>';
        }
        const isCurrent = token === pageInfo.currentPage;
        const label = currentLang === 'pt' ? `Página ${token}` : `Page ${token}`;
        const href = escapeHtml(buildPageHref(token));
        return `<a href="${href}" class="archive-page-btn${isCurrent ? ' is-current' : ''}" data-archive-page="${token}" aria-label="${label}"${isCurrent ? ' aria-current="page"' : ''}>${token}</a>`;
      }).join('');

      const prevControlHtml = isFirst
        ? `<span class="archive-page-btn archive-page-nav" aria-disabled="true">${escapeHtml(t.archive_page_prev)}</span>`
        : `<a href="${escapeHtml(buildPageHref(pageInfo.currentPage - 1))}" class="archive-page-btn archive-page-nav" data-archive-page="${pageInfo.currentPage - 1}">${escapeHtml(t.archive_page_prev)}</a>`;

      const nextControlHtml = isLast
        ? `<span class="archive-page-btn archive-page-nav" aria-disabled="true">${escapeHtml(t.archive_page_next)}</span>`
        : `<a href="${escapeHtml(buildPageHref(pageInfo.currentPage + 1))}" class="archive-page-btn archive-page-nav" data-archive-page="${pageInfo.currentPage + 1}">${escapeHtml(t.archive_page_next)}</a>`;

      controlsHtml = `
        <div class="archive-pagination-controls">
          ${prevControlHtml}
          ${pageButtonsHtml}
          ${nextControlHtml}
        </div>
      `;
    }

    paginationEl.innerHTML = `
      <p class="archive-pagination-summary" role="status" aria-live="polite">${escapeHtml(summaryText)}</p>
      ${controlsHtml}
    `;
  }

  function scrollToArchiveFilters() {
    const filtersEl = document.getElementById('archive-filters') || document.querySelector('.archive-filters');
    if (!filtersEl || typeof filtersEl.scrollIntoView !== 'function') return;
    const prefersReducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    filtersEl.scrollIntoView({ behavior: prefersReducedMotion ? 'auto' : 'smooth', block: 'start' });
  }

  function renderArchiveCatalog(options = {}) {
    const productsContainer = document.getElementById('products-grid-container');
    if (!productsContainer) return;

    const currentLang = STATE.lang;
    const catalogData = getCatalogData();
    const listToRender = catalogData[currentLang] || [];
    const paginationEl = document.getElementById('archive-pagination');
    const yearOptions = buildMagazineYearOptions(listToRender, currentLang);

    syncArchiveControls(yearOptions, currentLang);

    if (listToRender.length === 0) {
      const emptyTitle = currentLang === 'pt'
        ? 'Nenhuma edição publicada em Português'
        : 'No published English issues yet';
      const emptyText = currentLang === 'pt'
        ? 'Ainda não há edições impressas em Português cadastradas neste catálogo. Volte em breve ou confira a versão em Inglês.'
        : 'There are no published international English print editions in the catalog yet. Check back soon or switch to Portuguese.';

      productsContainer.innerHTML = `
        <div class="catalog-empty-state" role="status">
          <div class="catalog-empty-state-icon" aria-hidden="true">☠</div>
          <h3 class="pirata-title">${escapeHtml(emptyTitle)}</h3>
          <p>${escapeHtml(emptyText)}</p>
        </div>
      `;
      renderArchivePagination(paginationEl, { totalItems: 0 }, currentLang);
      if (options.syncUrl !== false) syncArchiveUrl();
      return;
    }

    const filteredItems = filterArchiveItems(listToRender, ARCHIVE_STATE.stock, ARCHIVE_STATE.year);
    const pageInfo = paginateArchiveItems(filteredItems, ARCHIVE_STATE.page, ARCHIVE_ITEMS_PER_PAGE);
    ARCHIVE_STATE.page = pageInfo.currentPage;

    if (pageInfo.totalItems === 0) {
      const t = TRANSLATIONS[currentLang] || TRANSLATIONS.pt;
      const emptyTitle = currentLang === 'pt'
        ? 'Nenhuma edição encontrada com esses filtros'
        : 'No issues match these filters';
      const emptyText = currentLang === 'pt'
        ? 'Tente combinar outro status de estoque ou selecionar outro ano da revista.'
        : 'Try another stock filter or choose a different zine year.';
      productsContainer.innerHTML = `
        <div class="catalog-empty-state" role="status">
          <div class="catalog-empty-state-icon" aria-hidden="true">☠</div>
          <h3 class="pirata-title">${escapeHtml(emptyTitle)}</h3>
          <p>${escapeHtml(emptyText)}</p>
          <button type="button" class="btn-brutal btn-outline-decay btn-sm" data-archive-reset-filters>${escapeHtml(t.archive_clear_filters)}</button>
        </div>
      `;
      renderArchivePagination(paginationEl, pageInfo, currentLang);
    } else {
      productsContainer.innerHTML = pageInfo.items
        .map(zine => renderProductCardHtml(zine, currentLang))
        .join('');
      renderArchivePagination(paginationEl, pageInfo, currentLang);
    }

    if (options.syncUrl !== false) syncArchiveUrl();
    if (options.shouldScroll) scrollToArchiveFilters();
  }

  function renderProductCardHtml(zine, currentLang, options = {}) {
    const isSoldOut = !zine.inStock || zine.stockStatus === 'soldout';
    const isLowStock = !isSoldOut && zine.stockStatus === 'low';

    const stockBadge = isSoldOut
      ? `<span class="tape-tag dark">${currentLang === 'pt' ? 'ESGOTADO' : 'SOLD OUT'}</span>`
      : isLowStock
        ? `<span class="tape-tag warning">${currentLang === 'pt' ? 'ÚLTIMAS UNIDADES' : 'LAST COPIES'}</span>`
        : `<span class="tape-tag blood">${currentLang === 'pt' ? 'EM ESTOQUE' : 'IN STOCK'}</span>`;

    const langBadge = options.showLangBadge && zine.editionLang
      ? `<span class="tape-tag dark band-search-lang-badge">${escapeHtml(String(zine.editionLang).toUpperCase())}</span>`
      : '';

    const buyBtn = !isSoldOut
      ? `<button class="btn-brutal btn-blood btn-sm" onclick="ArmamentoBelico.addToCart('${escapeHtml(zine.id)}')">
           <span class="inverted-cross">✝</span> ${currentLang === 'pt' ? 'Comprar Cópia' : 'Buy Copy'}
         </button>`
      : `<button class="btn-sold-out" disabled>${currentLang === 'pt' ? 'Esgotado' : 'Sold Out'}</button>`;

    const safeTitle = escapeHtml(zine.title);
    const safeCover = escapeHtml(zine.cover);
    const safeDetailUrl = zine.detailUrl ? escapeHtml(zine.detailUrl) : '';
    const priceHtml = !isSoldOut
      ? `<span class="product-price">${escapeHtml(formatCurrency(zine.price, zine.currency))}</span>`
      : '';

    const coverHtml = safeDetailUrl
      ? `<a href="${safeDetailUrl}" class="product-cover-link" aria-label="${currentLang === 'pt' ? `Ver detalhes de ${safeTitle}` : `View details for ${safeTitle}`}">
           <img src="${safeCover}" alt="${safeTitle}" class="xerox-img" loading="lazy" decoding="async">
         </a>`
      : `<img src="${safeCover}" alt="${safeTitle}" class="xerox-img" loading="lazy" decoding="async">`;

    const titleHtml = safeDetailUrl
      ? `<h3 class="product-title pirata-title"><a href="${safeDetailUrl}">${safeTitle}</a></h3>`
      : `<h3 class="product-title pirata-title">${safeTitle}</h3>`;

    const detailsLinkHtml = safeDetailUrl
      ? `<a href="${safeDetailUrl}" class="product-details-link">
           ${currentLang === 'pt' ? 'Ver detalhes da edição' : 'View issue details'} <i class="fa-solid fa-arrow-right" aria-hidden="true"></i>
         </a>`
      : '';

    const bandsHtml = zine.bands
      ? `<p class="product-bands-list"><strong>${currentLang === 'pt' ? 'Destaques:' : 'Featuring:'}</strong> ${escapeHtml(zine.bands)}</p>`
      : '';

    const highlightHtml = options.highlightHtml || '';

    return `
      <article class="product-card" data-stock="${isSoldOut ? 'soldout' : 'instock'}">
        <div class="product-badge-wrap">
          ${stockBadge}
          ${langBadge}
        </div>
        <div class="product-cover-wrap">
          ${coverHtml}
        </div>
        <div class="product-info">
          ${highlightHtml}
          <span class="product-edition-number">${escapeHtml(zine.date || '')}</span>
          ${titleHtml}
          ${bandsHtml}
          ${detailsLinkHtml}
          <div class="product-price-bar${isSoldOut ? ' is-soldout' : ''}">
            ${priceHtml}
            ${buyBtn}
          </div>
        </div>
      </article>
    `;
  }

  // --- RENDERIZAÇÃO DOS PRODUTOS / EDIÇÕES (DADOS REAIS DO BACKEND) ---
  function renderProducts() {
    const productsContainer = document.getElementById('products-grid-container');
    if (!productsContainer) return;

    const isArchivePage = document.body.classList.contains('page-arquivo');
    if (isArchivePage) {
      renderArchiveCatalog({ syncUrl: true, shouldScroll: false });
      return;
    }

    const currentLang = STATE.lang;
    const catalogData = getCatalogData();
    const listToRender = catalogData[currentLang] || [];

    if (listToRender.length === 0) {
      const emptyTitle = currentLang === 'pt'
        ? 'Nenhuma edição disponível no momento'
        : 'No English issues currently in stock';
      const emptyText = currentLang === 'pt'
        ? 'Todas as edições em Português cadastradas estão esgotadas ou em preparo na gráfica. Explore o arquivo completo para consultar edições históricas.'
        : 'No English print editions are currently available in stock. Browse the archive or check back soon for upcoming press runs.';
      const emptyAction = `<a href="/arquivo" class="btn-brutal btn-outline-decay btn-sm">${currentLang === 'pt' ? 'Explorar Arquivo Completo' : 'Explore Full Archive'}</a>`;

      productsContainer.innerHTML = `
        <div class="catalog-empty-state" role="status">
          <div class="catalog-empty-state-icon" aria-hidden="true">☠</div>
          <h3 class="pirata-title">${escapeHtml(emptyTitle)}</h3>
          <p>${escapeHtml(emptyText)}</p>
          ${emptyAction}
        </div>
      `;
      return;
    }

    productsContainer.innerHTML = listToRender
      .map(zine => renderProductCardHtml(zine, currentLang))
      .join('');
  }

  function renderBandInterviewSearchState() {
    const statusEl = document.getElementById('band-interview-search-status');
    const resultsEl = document.getElementById('band-interview-search-results');
    if (!statusEl || !resultsEl) return;

    const currentLang = STATE.lang;
    const isPt = currentLang === 'pt';
    const query = interviewSearchState.query;

    if (interviewSearchState.status === 'idle') {
      statusEl.hidden = true;
      statusEl.textContent = '';
      resultsEl.innerHTML = '';
      return;
    }

    if (interviewSearchState.status === 'minlength') {
      statusEl.hidden = false;
      statusEl.className = 'band-search-status is-warning';
      statusEl.textContent = isPt
        ? 'Digite pelo menos 2 caracteres do nome da banda para pesquisar.'
        : 'Type at least 2 characters of the band name to search.';
      resultsEl.innerHTML = '';
      return;
    }

    if (interviewSearchState.status === 'loading') {
      statusEl.hidden = false;
      statusEl.className = 'band-search-status';
      statusEl.textContent = isPt
        ? 'Buscando nos arquivos de entrevistas...'
        : 'Searching the interview archive...';
      resultsEl.innerHTML = '';
      return;
    }

    if (interviewSearchState.status === 'error') {
      statusEl.hidden = false;
      statusEl.className = 'band-search-status is-error';
      statusEl.textContent = isPt
        ? 'Não foi possível realizar a busca agora. Tente novamente em instantes.'
        : 'Could not complete the search right now. Please try again shortly.';
      resultsEl.innerHTML = '';
      return;
    }

    if (interviewSearchState.status === 'empty') {
      statusEl.hidden = true;
      statusEl.textContent = '';
      const suggestUrl = `/indique?banda=${encodeURIComponent(query)}#indicar-banda`;
      const safeQuery = escapeHtml(query);
      resultsEl.innerHTML = `
        <div class="band-search-empty" role="status">
          <p class="band-search-empty-title pirata-title">
            ${isPt ? `Nenhuma entrevista encontrada para "${safeQuery}"` : `No interview found for "${safeQuery}"`}
          </p>
          <p class="band-search-empty-text">
            ${isPt
              ? 'Essa banda ainda não consta nas entrevistas das edições publicadas. Que tal sugerir uma entrevista na aba de indicações?'
              : 'This band is not listed in the interviews of published issues yet. Why not suggest an interview on the band suggestions page?'}
          </p>
          <a href="${suggestUrl}" class="btn-brutal btn-outline-decay btn-sm">
            <span class="inverted-cross">✝</span> ${isPt ? 'Sugerir na aba de Indicações' : 'Suggest on Band Suggestions'}
          </a>
        </div>
      `;
      return;
    }

    const items = interviewSearchState.results;
    statusEl.hidden = false;
    statusEl.className = 'band-search-status is-success';
    statusEl.textContent = isPt
      ? `${items.length} ${items.length === 1 ? 'edição encontrada' : 'edições encontradas'} para "${query}".`
      : `${items.length} ${items.length === 1 ? 'issue found' : 'issues found'} for "${query}".`;

    const cardsHtml = items.map(item => {
      const bands = Array.isArray(item.bandasEncontradas) ? item.bandasEncontradas : [];
      const bandsLabel = bands.map(b => `<strong>${escapeHtml(b)}</strong>`).join(', ');
      const message = isPt
        ? (bands.length === 1
          ? `A banda ${bandsLabel} foi entrevistada nesta edição.`
          : `As bandas ${bandsLabel} foram entrevistadas nesta edição.`)
        : (bands.length === 1
          ? `The band ${bandsLabel} was interviewed in this issue.`
          : `The bands ${bandsLabel} were interviewed in this issue.`);
      const highlightHtml = `<p class="band-search-highlight"><i class="fa-solid fa-microphone-lines" aria-hidden="true"></i> <span>${message}</span></p>`;
      return renderProductCardHtml(item.edicao, currentLang, { highlightHtml, showLangBadge: true });
    }).join('');

    resultsEl.innerHTML = `<div class="products-grid band-search-grid">${cardsHtml}</div>`;
  }

  function initBandInterviewSearch() {
    const form = document.getElementById('band-interview-search-form');
    const input = document.getElementById('band-interview-search-input');
    if (!form || !input) return;

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const query = input.value.trim().slice(0, 120);
      interviewSearchState.query = query;

      if (query.length < 2) {
        interviewSearchState.status = 'minlength';
        interviewSearchState.results = [];
        renderBandInterviewSearchState();
        input.focus();
        return;
      }

      interviewSearchState.status = 'loading';
      interviewSearchState.results = [];
      renderBandInterviewSearchState();

      try {
        const response = await fetch(`/api/entrevistas/buscar?q=${encodeURIComponent(query)}`, {
          headers: { Accept: 'application/json' }
        });
        if (!response.ok) {
          throw new Error(`HTTP ${response.status}`);
        }
        const data = await response.json();
        const results = Array.isArray(data) ? data : [];
        interviewSearchState.results = results;
        interviewSearchState.status = results.length > 0 ? 'results' : 'empty';
      } catch (_) {
        interviewSearchState.results = [];
        interviewSearchState.status = 'error';
      }

      renderBandInterviewSearchState();
    });
  }

  function ensureCartSummaryElement(cartTotalVal) {
    let summaryEl = document.getElementById('cart-summary-breakdown');
    if (!summaryEl) {
      const totalLine = cartTotalVal.closest('.cart-total-line');
      if (totalLine && totalLine.parentNode) {
        summaryEl = document.createElement('div');
        summaryEl.id = 'cart-summary-breakdown';
        summaryEl.className = 'cart-summary-breakdown';
        totalLine.parentNode.insertBefore(summaryEl, totalLine);
      }
    }
    return summaryEl;
  }

  // --- RENDERIZAÇÃO DO CARRINHO ---
  function renderCart() {
    const cartItemsContainer = document.getElementById('cart-items-container');
    const cartTotalVal = document.getElementById('cart-total-val');
    const cartCheckoutArea = document.getElementById('cart-checkout-actions');

    if (!cartItemsContainer || !cartTotalVal || !cartCheckoutArea) return;

    const summaryEl = ensureCartSummaryElement(cartTotalVal);
    const isPtUi = STATE.lang === 'pt';

    if (STATE.cart.length === 0) {
      if (STATE.showOrderThankYou) {
        cartItemsContainer.innerHTML = `
          <div class="cart-thank-you-box" role="status" aria-live="polite">
            <p class="cart-thank-you-icon" aria-hidden="true">☠</p>
            <h4 class="cart-thank-you-title">${isPtUi ? 'Obrigado pelo seu pedido!' : 'Thank you for your order!'}</h4>
            <p class="cart-thank-you-text">
              ${isPtUi
                ? 'Seu apoio fortalece o Armamento Bélico Zine e o verdadeiro underground. Em breve entraremos em contato para confirmar os detalhes do envio.'
                : 'Your support keeps Armamento Bélico Zine and the true underground alive. We will follow up with your shipping details shortly.'}
            </p>
          </div>
        `;
      } else {
        cartItemsContainer.innerHTML = `
          <div class="cart-empty-message">
            <p style="font-size: 2.5rem; margin-bottom: 10px;">☠</p>
            <p>${isPtUi ? 'Seu caixão está vazio. Nenhum fanzine adicionado.' : 'Your coffin is empty. No zines summoned.'}</p>
          </div>
        `;
      }
      if (summaryEl) {
        summaryEl.hidden = true;
        summaryEl.innerHTML = '';
      }
      cartTotalVal.textContent = formatCurrency(0, isPtUi ? 'R$' : '€');
      cartCheckoutArea.innerHTML = '';
      return;
    }

    let itemsHtml = '';
    const currency = STATE.cart[0].currency === '€' ? '€' : 'R$';
    const isEurCart = currency === '€';

    STATE.cart.forEach(item => {
      const formattedPrice = formatCurrency(item.price, currency);
      const safeId = escapeHtml(item.id);
      const safeTitle = escapeHtml(item.title);
      const safeCover = escapeHtml(item.cover);

      itemsHtml += `
        <div class="cart-item-row">
          <div class="cart-item-thumb">
            <img src="${safeCover}" alt="${safeTitle}">
          </div>
          <div>
            <h4 class="cart-item-title">${safeTitle}</h4>
            <span class="cart-item-unit-price">${escapeHtml(formattedPrice)} ${isPtUi ? 'un' : 'ea'}</span>
            <div class="cart-qty-ctrl">
              <button class="qty-btn" onclick="ArmamentoBelico.updateQuantity('${safeId}', -1)">-</button>
              <span class="qty-number">${item.quantity}</span>
              <button class="qty-btn" onclick="ArmamentoBelico.updateQuantity('${safeId}', 1)">+</button>
            </div>
          </div>
          <button class="cart-item-remove-btn" title="${isPtUi ? 'Remover' : 'Remove'}" onclick="ArmamentoBelico.removeFromCart('${safeId}')">✕</button>
        </div>
      `;
    });

    const totalQty = getCartItemCount();
    const subtotal = getCartSubtotal();
    const shipping = calculateShipping(totalQty, currency);
    const paypalSummary = isEurCart ? calculatePayPalEurSummary(subtotal + shipping) : null;
    const total = isEurCart ? paypalSummary.total : roundHalfUp2(subtotal + shipping);

    if (summaryEl) {
      const itemUnitLabel = isPtUi
        ? (totalQty === 1 ? 'edição' : 'edições')
        : (totalQty === 1 ? 'issue' : 'issues');
      const subtotalLabel = `Subtotal (${totalQty} ${itemUnitLabel}):`;
      const shippingLabel = isEurCart
        ? (isPtUi ? 'Frete Internacional (Airmail):' : 'Shipping (Registered Airmail):')
        : (isPtUi ? 'Frete (Correios):' : 'Shipping (Brazil Correios):');
      const paypalFeeLineHtml = isEurCart
        ? `
          <div class="cart-summary-line cart-summary-line--fee">
            <span>${isPtUi ? 'Taxa PayPal (Internacional):' : 'PayPal Fee:'}</span>
            <strong id="cart-paypal-fee-val">${formatCurrency(paypalSummary.fee, currency)}</strong>
          </div>
        `
        : '';

      summaryEl.hidden = false;
      summaryEl.innerHTML = `
        <div class="cart-summary-line">
          <span>${subtotalLabel}</span>
          <strong id="cart-subtotal-val">${formatCurrency(subtotal, currency)}</strong>
        </div>
        <div class="cart-summary-line">
          <span>${shippingLabel}</span>
          <strong id="cart-shipping-val">${formatCurrency(shipping, currency)}</strong>
        </div>
        ${paypalFeeLineHtml}
      `;
    }

    cartItemsContainer.innerHTML = itemsHtml;
    cartTotalVal.textContent = formatCurrency(total, currency);

    if (STATE.pendingOrderConfirmation) {
      cartCheckoutArea.innerHTML = `
        <div class="cart-order-confirm-box" role="region" aria-live="polite" aria-label="${isPtUi ? 'Confirmação de Pedido' : 'Order Confirmation'}">
          <p class="cart-order-confirm-question">
            ${isPtUi ? 'O pedido foi realizado com sucesso?' : 'Was the order placed successfully?'}
          </p>
          <p class="cart-order-confirm-hint">
            ${isPtUi
              ? 'Se você já concluiu o envio do pedido, confirme abaixo para limpar o carrinho.'
              : 'If you completed your checkout, confirm below to clear your cart.'}
          </p>
          <div class="cart-order-confirm-actions">
            <button type="button" id="cart-confirm-yes-btn" class="btn-confirm-yes">
              <i class="fa-solid fa-check" aria-hidden="true"></i> ${isPtUi ? 'Sim' : 'Yes'}
            </button>
            <button type="button" id="cart-confirm-no-btn" class="btn-confirm-no">
              <i class="fa-solid fa-xmark" aria-hidden="true"></i> ${isPtUi ? 'Não' : 'No'}
            </button>
          </div>
        </div>
      `;

      const yesBtn = document.getElementById('cart-confirm-yes-btn');
      const noBtn = document.getElementById('cart-confirm-no-btn');
      if (yesBtn) yesBtn.addEventListener('click', confirmOrderSuccess);
      if (noBtn) noBtn.addEventListener('click', dismissOrderConfirmation);
      return;
    }

    // REGRA DE CHECKOUT GUIADA PELA MOEDA DO CARRINHO: R$ -> WhatsApp (Brasil) | € -> PayPal (Internacional)
    const returningLabel = isPtUi
      ? 'Já sou cliente (não preciso informar novamente o endereço)'
      : 'I am a returning customer (no need to enter my address again)';
    const legendText = isEurCart
      ? (isPtUi ? 'Endereço de Entrega Internacional' : 'International Shipping Address')
      : (isPtUi ? 'Endereço de Entrega' : 'Shipping Address (Brazil)');

    const labels = isPtUi
      ? {
          fullName: 'Nome Completo',
          fullNameErr: 'Informe seu nome completo.',
          country: 'País',
          countryErr: 'Informe o país de destino.',
          zip: isEurCart ? 'Código Postal / ZIP' : 'CEP',
          zipErr: isEurCart ? 'Informe o código postal.' : 'Informe o CEP.',
          street: 'Rua / Logradouro',
          streetErr: 'Informe a rua ou logradouro.',
          number: 'Número',
          numberErr: 'Informe o número.',
          complement: 'Complemento (opcional)',
          neighborhood: isEurCart ? 'Bairro / Distrito (opcional)' : 'Bairro',
          neighborhoodErr: 'Informe o bairro.',
          city: 'Cidade',
          cityErr: 'Informe a cidade.',
          state: isEurCart ? 'Estado / Província' : 'Estado (UF)',
          stateErr: 'Informe o estado.'
        }
      : {
          fullName: 'Full Name',
          fullNameErr: 'Enter your full name.',
          country: 'Country',
          countryErr: 'Enter your destination country.',
          zip: 'Postal Code / ZIP',
          zipErr: 'Enter your postal code.',
          street: 'Street Address',
          streetErr: 'Enter your street address.',
          number: 'Number',
          numberErr: 'Enter the street number.',
          complement: 'Apt / Suite (optional)',
          neighborhood: isEurCart ? 'District / Neighborhood (optional)' : 'District / Neighborhood',
          neighborhoodErr: 'Enter your district or neighborhood.',
          city: 'City',
          cityErr: 'Enter your city.',
          state: 'State / Province',
          stateErr: 'Enter your state or province.'
        };

    const reqAttr = STATE.isReturningCustomer ? '' : 'required';
    const neighborhoodReqAttr = (!STATE.isReturningCustomer && !isEurCart) ? 'required' : '';
    const hiddenDisabledAttr = STATE.isReturningCustomer ? 'hidden disabled' : '';

    const countryFieldHtml = isEurCart
      ? `
          <div class="cart-address-field">
            <label for="cart-addr-country">${labels.country} <span aria-hidden="true">*</span></label>
            <input type="text" id="cart-addr-country" name="country" class="form-control cart-address-input" autocomplete="country-name" maxlength="80" data-error="err-cart-country" data-addr-key="country" ${reqAttr}>
            <div id="err-cart-country" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.countryErr}</div>
          </div>
        `
      : '';

    const paymentFieldsetHtml = !isEurCart
      ? `
        <fieldset class="cart-payment-fieldset" id="cart-payment-fieldset">
          <legend>${isPtUi ? 'Forma de Pagamento' : 'Payment Method'}</legend>
          <div class="cart-payment-options">
            <label class="cart-payment-option">
              <input type="radio" name="payment_method" value="pix" ${STATE.paymentMethod === 'pix' ? 'checked' : ''} required>
              <span class="cart-payment-card">
                <i class="fa-brands fa-pix cart-payment-icon" aria-hidden="true"></i>
                <span class="cart-payment-label">Pix</span>
              </span>
            </label>
            <label class="cart-payment-option">
              <input type="radio" name="payment_method" value="card" ${STATE.paymentMethod === 'card' ? 'checked' : ''}>
              <span class="cart-payment-card">
                <i class="fa-solid fa-credit-card cart-payment-icon" aria-hidden="true"></i>
                <span class="cart-payment-label">${isPtUi ? 'Cartão de Crédito' : 'Credit Card'}</span>
              </span>
            </label>
          </div>
        </fieldset>
      `
      : '';

    const submitBtnHtml = !isEurCart
      ? `
        <button type="submit" class="btn-whatsapp-checkout">
          <i class="fa-brands fa-whatsapp" style="font-size: 1.2rem;" aria-hidden="true"></i> ${isPtUi ? 'Finalizar Pedido via WhatsApp' : 'Order via WhatsApp (BRL)'}
        </button>
        <p class="cart-checkout-note">
          ${isPtUi
            ? 'Seu pedido será gerado e enviado diretamente para o editor via WhatsApp.'
            : 'Your Brazilian order will be sent directly to the editor via WhatsApp.'}
        </p>
      `
      : `
        <button type="submit" class="btn-paypal-checkout">
          <i class="fa-brands fa-paypal" style="font-size: 1.2rem;" aria-hidden="true"></i> ${isPtUi ? 'Pagar com PayPal (Euro • €)' : 'Checkout with PayPal (EUR • Worldwide)'}
        </button>
        <p class="cart-checkout-note">
          ${isPtUi
            ? 'Pagamento internacional em Euro (€) via PayPal com taxa inclusa. Envio registrado mundial.'
            : 'Safe international payment in Euro (€) via PayPal (fee included). Registered worldwide airmail.'}
        </p>
      `;

    cartCheckoutArea.innerHTML = `
      <form id="cart-checkout-form" class="cart-checkout-form" novalidate aria-label="${isPtUi ? 'Finalizar Pedido' : 'Order Checkout'}">
        <div class="checkbox-inline cart-returning-option">
          <input type="checkbox" id="cart-returning-customer" name="returning_customer" ${STATE.isReturningCustomer ? 'checked' : ''}>
          <label for="cart-returning-customer">${returningLabel}</label>
        </div>

        <fieldset id="cart-address-fieldset" class="cart-address-fieldset" ${hiddenDisabledAttr}>
          <legend>${legendText}</legend>

          <div class="cart-address-field">
            <label for="cart-addr-name">${labels.fullName} <span aria-hidden="true">*</span></label>
            <input type="text" id="cart-addr-name" name="full_name" class="form-control cart-address-input" autocomplete="name" maxlength="120" data-error="err-cart-name" data-addr-key="fullName" ${reqAttr}>
            <div id="err-cart-name" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.fullNameErr}</div>
          </div>

          ${countryFieldHtml}

          <div class="cart-address-grid">
            <div class="cart-address-field">
              <label for="cart-addr-zip">${labels.zip} <span aria-hidden="true">*</span></label>
              <input type="text" id="cart-addr-zip" name="postal_code" class="form-control cart-address-input" inputmode="${isEurCart ? 'text' : 'numeric'}" autocomplete="postal-code" maxlength="20" data-error="err-cart-zip" data-addr-key="zip" ${reqAttr}>
              <div id="err-cart-zip" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.zipErr}</div>
            </div>

            <div class="cart-address-field">
              <label for="cart-addr-number">${labels.number} <span aria-hidden="true">*</span></label>
              <input type="text" id="cart-addr-number" name="number" class="form-control cart-address-input" autocomplete="off" maxlength="20" data-error="err-cart-number" data-addr-key="number" ${reqAttr}>
              <div id="err-cart-number" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.numberErr}</div>
            </div>
          </div>

          <div class="cart-address-field">
            <label for="cart-addr-street">${labels.street} <span aria-hidden="true">*</span></label>
            <input type="text" id="cart-addr-street" name="street" class="form-control cart-address-input" autocomplete="address-line1" maxlength="140" data-error="err-cart-street" data-addr-key="street" ${reqAttr}>
            <div id="err-cart-street" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.streetErr}</div>
          </div>

          <div class="cart-address-field">
            <label for="cart-addr-complement">${labels.complement}</label>
            <input type="text" id="cart-addr-complement" name="complement" class="form-control cart-address-input" autocomplete="address-line2" maxlength="100" data-addr-key="complement">
          </div>

          <div class="cart-address-field">
            <label for="cart-addr-neighborhood">${labels.neighborhood}${isEurCart ? '' : ' <span aria-hidden="true">*</span>'}</label>
            <input type="text" id="cart-addr-neighborhood" name="neighborhood" class="form-control cart-address-input" autocomplete="address-level3" maxlength="80" ${isEurCart ? '' : 'data-error="err-cart-neighborhood"'} data-addr-key="neighborhood" ${neighborhoodReqAttr}>
            ${isEurCart ? '' : `<div id="err-cart-neighborhood" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.neighborhoodErr}</div>`}
          </div>

          <div class="cart-address-grid">
            <div class="cart-address-field">
              <label for="cart-addr-city">${labels.city} <span aria-hidden="true">*</span></label>
              <input type="text" id="cart-addr-city" name="city" class="form-control cart-address-input" autocomplete="address-level2" maxlength="80" data-error="err-cart-city" data-addr-key="city" ${reqAttr}>
              <div id="err-cart-city" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.cityErr}</div>
            </div>

            <div class="cart-address-field">
              <label for="cart-addr-state">${labels.state} <span aria-hidden="true">*</span></label>
              <input type="text" id="cart-addr-state" name="state" class="form-control cart-address-input" autocomplete="address-level1" maxlength="40" data-error="err-cart-state" data-addr-key="state" ${reqAttr}>
              <div id="err-cart-state" class="error-msg"><i class="fa-solid fa-circle-xmark" aria-hidden="true"></i> ${labels.stateErr}</div>
            </div>
          </div>
        </fieldset>

        ${paymentFieldsetHtml}

        ${submitBtnHtml}
      </form>
    `;

    const checkoutForm = document.getElementById('cart-checkout-form');
    const returningCheckbox = document.getElementById('cart-returning-customer');
    const addressFieldset = document.getElementById('cart-address-fieldset');
    const addressInputs = checkoutForm ? [...checkoutForm.querySelectorAll('[data-addr-key]')] : [];
    const paymentRadios = checkoutForm ? [...checkoutForm.querySelectorAll('input[name="payment_method"]')] : [];

    paymentRadios.forEach(radio => {
      radio.addEventListener('change', () => {
        if (radio.checked) {
          STATE.paymentMethod = radio.value === 'card' ? 'card' : 'pix';
          localStorage.setItem('ab_payment_method', STATE.paymentMethod);
        }
      });
    });

    addressInputs.forEach(input => {
      const key = input.dataset.addrKey;
      input.value = STATE.checkoutAddress[key] || '';
    });

    const isOptionalAddressKey = (key) => key === 'complement' || (isEurCart && key === 'neighborhood');

    const syncFieldWhitespace = (input) => {
      if (STATE.isReturningCustomer || isOptionalAddressKey(input.dataset.addrKey)) {
        input.setCustomValidity('');
        return;
      }
      if (input.value.length > 0 && input.value.trim().length === 0) {
        const errEl = document.getElementById(input.dataset.error || '');
        input.setCustomValidity(errEl ? errEl.textContent.trim() : 'Campo obrigatório.');
      } else {
        input.setCustomValidity('');
      }
    };

    if (checkoutForm) {
      setupAccessibleFormValidation(checkoutForm);

      if (returningCheckbox && addressFieldset) {
        returningCheckbox.addEventListener('change', () => {
          STATE.isReturningCustomer = returningCheckbox.checked;
          localStorage.setItem('ab_returning_customer', String(STATE.isReturningCustomer));
          addressFieldset.hidden = STATE.isReturningCustomer;
          addressFieldset.disabled = STATE.isReturningCustomer;

          addressInputs.forEach(input => {
            if (!isOptionalAddressKey(input.dataset.addrKey)) {
              input.required = !STATE.isReturningCustomer;
            }
            if (STATE.isReturningCustomer) {
              input.setCustomValidity('');
              input.classList.remove('user-invalid-fallback');
              input.setAttribute('aria-invalid', 'false');
            } else {
              syncFieldWhitespace(input);
            }
          });
        });
      }

      addressInputs.forEach(input => {
        input.addEventListener('input', () => {
          STATE.checkoutAddress[input.dataset.addrKey] = input.value;
          localStorage.setItem('ab_checkout_address_v2', JSON.stringify(STATE.checkoutAddress));
          syncFieldWhitespace(input);
        });
        input.addEventListener('blur', () => syncFieldWhitespace(input));
      });

      checkoutForm.addEventListener('submit', (e) => {
        e.preventDefault();
        addressInputs.forEach(syncFieldWhitespace);
        if (!checkoutForm.checkValidity()) {
          const firstInvalid = checkoutForm.querySelector(':invalid');
          if (firstInvalid) firstInvalid.focus();
          return;
        }
        if (isEurCart) {
          checkoutPayPal();
        } else {
          checkoutWhatsApp();
        }
      });
    }
  }

  function hasValidShippingAddress(isEurCart = false) {
    if (STATE.isReturningCustomer) return true;
    const a = STATE.checkoutAddress;
    const requiredValues = isEurCart
      ? [a.fullName, a.country, a.zip, a.street, a.number, a.city, a.state]
      : [a.fullName, a.zip, a.street, a.number, a.neighborhood, a.city, a.state];
    return requiredValues.every(val => typeof val === 'string' && val.trim().length > 0);
  }

  // --- CHECKOUT VIA WHATSAPP (VERSÃO PT / BRL) ---
  function checkoutWhatsApp() {
    if (STATE.cart.length === 0) return;

    if (!hasValidShippingAddress(false)) {
      const firstInvalid = document.querySelector('#cart-checkout-form :invalid');
      if (firstInvalid) firstInvalid.focus();
      return;
    }

    let message = `*👺 PEDIDO DE FANZINES - ARMAMENTO BÉLICO 👺*\n\n`;
    message += `Olá! Gostaria de encomendar os seguintes exemplares impressos:\n\n`;

    const currency = STATE.cart[0].currency || 'R$';
    let subtotal = 0;
    STATE.cart.forEach((item, index) => {
      const itemSubtotal = item.price * item.quantity;
      subtotal += itemSubtotal;
      message += `${index + 1}. *${item.title}*\n`;
      message += `   Qtd: ${item.quantity}x | Subtotal: ${formatCurrency(itemSubtotal, currency)}\n`;
    });

    const totalQty = getCartItemCount();
    const shipping = calculateShipping(totalQty, currency);
    const total = subtotal + shipping;

    message += `\n*SUBTOTAL: ${formatCurrency(subtotal, currency)}*\n`;
    message += `*FRETE (CORREIOS - ${totalQty} ${totalQty === 1 ? 'edição' : 'edições'}): ${formatCurrency(shipping, currency)}*\n`;
    message += `*TOTAL DO PEDIDO: ${formatCurrency(total, currency)}*\n`;
    if (STATE.isReturningCustomer) {
      message += `\n*ENDEREÇO DE ENTREGA:*\nJá sou cliente (endereço já informado anteriormente).\n`;
    } else {
      const a = STATE.checkoutAddress;
      message += `\n*ENDEREÇO DE ENTREGA:*\n`;
      message += `• *Destinatário:* ${a.fullName.trim()}\n`;
      message += `• *Rua:* ${a.street.trim()}, nº ${a.number.trim()}\n`;
      if (a.complement.trim()) {
        message += `• *Complemento:* ${a.complement.trim()}\n`;
      }
      message += `• *Bairro:* ${a.neighborhood.trim()}\n`;
      message += `• *Cidade/UF:* ${a.city.trim()} - ${a.state.trim()}\n`;
      message += `• *CEP:* ${a.zip.trim()}\n`;
    }
    const isCard = STATE.paymentMethod === 'card';
    const paymentLabel = isCard ? 'Cartão de Crédito' : 'Pix';
    message += `\n*FORMA DE PAGAMENTO:* ${paymentLabel}\n`;
    message += isCard
      ? `\nPor favor, envie o link para pagamento via Cartão de Crédito!\n`
      : `\nPor favor, informe a chave PIX para pagamento!\n`;
    message += `Obrigado pelo suporte ao Metal subterrâneo!`;

    const encodedMessage = encodeURIComponent(message);
    const whatsappUrl = `https://wa.me/${STORE_CONFIG.whatsappNumber}?text=${encodedMessage}`;
    setPendingOrderConfirmation(true);
    renderCart();
    window.open(whatsappUrl, '_blank');
  }

  // --- CHECKOUT VIA PAYPAL (VERSÃO EN / EUR COM TAXA GROSS-UP) ---
  function checkoutPayPal() {
    if (STATE.cart.length === 0) return;

    if (!hasValidShippingAddress(true)) {
      const firstInvalid = document.querySelector('#cart-checkout-form :invalid');
      if (firstInvalid) firstInvalid.focus();
      return;
    }

    const currency = '€';
    const subtotal = getCartSubtotal();
    const shipping = calculateShipping(getCartItemCount(), currency);
    const paypalSummary = calculatePayPalEurSummary(subtotal + shipping);
    const totalStr = paypalSummary.total.toFixed(2);
    const itemsDescription = STATE.cart.map(i => `${i.quantity}x ${i.title}`).join(', ');
    const a = STATE.checkoutAddress;

    const addressParts = STATE.isReturningCustomer
      ? []
      : [
          a.fullName.trim(),
          `${a.street.trim()}, ${a.number.trim()}${a.complement.trim() ? ' (' + a.complement.trim() + ')' : ''}`,
          a.neighborhood.trim(),
          `${a.city.trim()} - ${a.state.trim()}`,
          a.zip.trim(),
          a.country.trim()
        ].filter(Boolean);

    const addressSummary = STATE.isReturningCustomer
      ? (STATE.lang === 'pt' ? 'Cliente recorrente (endereço já cadastrado)' : 'Returning customer (address on file)')
      : addressParts.join(', ');

    const paypalParams = new URLSearchParams({
      cmd: '_xclick',
      business: STORE_CONFIG.paypal.email,
      item_name: `Armamento Belico Zine - ${itemsDescription}`.slice(0, 127),
      amount: totalStr,
      currency_code: 'EUR',
      no_shipping: '2',
      custom: `${itemsDescription} | ${addressSummary}`.slice(0, 255)
    });

    if (!STATE.isReturningCustomer) {
      paypalParams.set('first_name', a.fullName.trim().slice(0, 32));
      paypalParams.set('address1', `${a.street.trim()}, ${a.number.trim()}`.slice(0, 100));
      const addr2 = [a.complement.trim(), a.neighborhood.trim()].filter(Boolean).join(' - ');
      if (addr2) paypalParams.set('address2', addr2.slice(0, 100));
      paypalParams.set('city', a.city.trim().slice(0, 40));
      paypalParams.set('state', a.state.trim().slice(0, 40));
      paypalParams.set('zip', a.zip.trim().slice(0, 32));
    }

    const paypalUrl = `https://www.paypal.com/cgi-bin/webscr?${paypalParams.toString()}`;
    const dialog = document.getElementById('paypal-checkout-confirm-dialog');

    if (!dialog || typeof dialog.showModal !== 'function') {
      setPendingOrderConfirmation(true);
      renderCart();
      window.open(paypalUrl, '_blank');
      showToast(STATE.lang === 'pt' ? 'Redirecionando para o PayPal...' : 'Redirecting to PayPal secure gateway...');
      return;
    }

    pendingPayPalCheckoutUrl = paypalUrl;
    const isPtUi = STATE.lang === 'pt';
    const titleEl = document.getElementById('paypal-confirm-title');
    const summaryEl = document.getElementById('paypal-confirm-summary');
    const recipientEl = document.getElementById('paypal-confirm-recipient');
    const cancelBtn = document.getElementById('paypal-confirm-cancel-btn');
    const proceedLabel = document.getElementById('paypal-confirm-proceed-label');

    if (titleEl) {
      titleEl.textContent = isPtUi ? 'Confirmar Pedido Internacional (PayPal)' : 'Confirm International PayPal Order';
    }
    if (summaryEl) {
      summaryEl.innerHTML = `
        <div class="paypal-summary-row">
          <span>${isPtUi ? 'Itens:' : 'Items:'}</span>
          <strong>${escapeHtml(itemsDescription)}</strong>
        </div>
        <div class="paypal-summary-row">
          <span>Subtotal:</span>
          <strong>${escapeHtml(formatCurrency(subtotal, currency))}</strong>
        </div>
        <div class="paypal-summary-row">
          <span>${isPtUi ? 'Frete (Registered Airmail):' : 'Shipping (Registered Airmail):'}</span>
          <strong>${escapeHtml(formatCurrency(shipping, currency))}</strong>
        </div>
        <div class="paypal-summary-row">
          <span>${isPtUi ? 'Taxa PayPal:' : 'PayPal Fee:'}</span>
          <strong>${escapeHtml(formatCurrency(paypalSummary.fee, currency))}</strong>
        </div>
        <div class="paypal-summary-row paypal-summary-row--total">
          <span>${isPtUi ? 'Total em Euro:' : 'Total (EUR):'}</span>
          <strong>${escapeHtml(formatCurrency(paypalSummary.total, currency))}</strong>
        </div>
        <div class="paypal-summary-address">
          <strong>${isPtUi ? 'Entrega:' : 'Shipping to:'}</strong> ${escapeHtml(addressSummary)}
        </div>
      `;
    }
    if (recipientEl) {
      recipientEl.textContent = isPtUi
        ? `Conta PayPal recebedora: ${STORE_CONFIG.paypal.email} (Moeda: EUR)`
        : `PayPal recipient: ${STORE_CONFIG.paypal.email} (Currency: EUR)`;
    }
    if (cancelBtn) {
      cancelBtn.textContent = isPtUi ? 'Cancelar' : 'Cancel';
    }
    if (proceedLabel) {
      proceedLabel.textContent = isPtUi ? 'Ir para o PayPal' : 'Proceed to PayPal';
    }

    dialog.showModal();
  }

  function initStoreModals() {
    const conflictDialog = document.getElementById('cart-currency-conflict-dialog');
    const conflictClose = document.getElementById('cart-conflict-close-btn');
    const conflictCancel = document.getElementById('cart-conflict-cancel-btn');
    const conflictReplace = document.getElementById('cart-conflict-replace-btn');

    const closeConflict = () => {
      pendingCartReplacementProduct = null;
      if (conflictDialog?.open) conflictDialog.close();
    };
    if (conflictClose) conflictClose.addEventListener('click', closeConflict);
    if (conflictCancel) conflictCancel.addEventListener('click', closeConflict);
    if (conflictReplace) {
      conflictReplace.addEventListener('click', () => {
        const nextProduct = pendingCartReplacementProduct;
        pendingCartReplacementProduct = null;
        if (conflictDialog?.open) conflictDialog.close();
        if (nextProduct) {
          STATE.cart = [];
          pushProductToCart(nextProduct);
        }
      });
    }

    const paypalDialog = document.getElementById('paypal-checkout-confirm-dialog');
    const paypalClose = document.getElementById('paypal-confirm-close-btn');
    const paypalCancel = document.getElementById('paypal-confirm-cancel-btn');
    const paypalProceed = document.getElementById('paypal-confirm-proceed-btn');

    const closePayPal = () => {
      pendingPayPalCheckoutUrl = null;
      if (paypalDialog?.open) paypalDialog.close();
    };
    if (paypalClose) paypalClose.addEventListener('click', closePayPal);
    if (paypalCancel) paypalCancel.addEventListener('click', closePayPal);
    if (paypalProceed) {
      paypalProceed.addEventListener('click', () => {
        const targetUrl = pendingPayPalCheckoutUrl;
        pendingPayPalCheckoutUrl = null;
        if (paypalDialog?.open) paypalDialog.close();
        if (targetUrl) {
          setPendingOrderConfirmation(true);
          renderCart();
          window.open(targetUrl, '_blank');
          showToast(STATE.lang === 'pt' ? 'Redirecionando para o PayPal...' : 'Redirecting to PayPal secure gateway...');
        }
      });
    }
  }

  // --- TOAST DE NOTIFICAÇÃO ---
  function showToast(message) {
    let toast = document.getElementById('toast-notice');
    if (!toast) {
      toast = document.createElement('div');
      toast.id = 'toast-notice';
      toast.className = 'toast-notice';
      document.body.appendChild(toast);
    }
    toast.textContent = message;
    toast.classList.add('show');
    setTimeout(() => {
      toast.classList.remove('show');
    }, 3200);
  }

  // --- CONTROLES DO MODAL / DRAWER DO CARRINHO ---
  function openCartDrawer() {
    const drawer = document.getElementById('cart-drawer');
    const overlay = document.getElementById('cart-overlay');
    if (drawer && overlay) {
      drawer.classList.add('open');
      overlay.classList.add('open');
      renderCart();
    }
  }

  function closeCartDrawer() {
    const drawer = document.getElementById('cart-drawer');
    const overlay = document.getElementById('cart-overlay');
    if (drawer && overlay) {
      drawer.classList.remove('open');
      overlay.classList.remove('open');
    }
    if (STATE.showOrderThankYou) {
      STATE.showOrderThankYou = false;
    }
  }

  // --- FILTROS E PAGINAÇÃO DA PÁGINA ARQUIVO ---
  function setupArchiveFilters() {
    if (!document.body.classList.contains('page-arquivo')) return;

    const initial = parseArchiveQueryParams(window.location.search);
    ARCHIVE_STATE.stock = initial.stock;
    ARCHIVE_STATE.year = initial.year;
    ARCHIVE_STATE.page = initial.page;

    const filterButtons = document.querySelectorAll('.archive-filters .filter-btn');
    filterButtons.forEach(btn => {
      btn.addEventListener('click', () => {
        const nextStock = btn.getAttribute('data-filter') || 'all';
        if (!ARCHIVE_ALLOWED_STOCK_FILTERS.has(nextStock)) return;
        if (ARCHIVE_STATE.stock === nextStock && ARCHIVE_STATE.page === 1) return;
        ARCHIVE_STATE.stock = nextStock;
        ARCHIVE_STATE.page = 1;
        renderArchiveCatalog({ syncUrl: true, shouldScroll: false });
      });
    });

    const yearSelect = document.getElementById('archive-year-filter');
    if (yearSelect) {
      yearSelect.addEventListener('change', () => {
        ARCHIVE_STATE.year = yearSelect.value || 'all';
        ARCHIVE_STATE.page = 1;
        renderArchiveCatalog({ syncUrl: true, shouldScroll: false });
      });
    }

    const paginationEl = document.getElementById('archive-pagination');
    if (paginationEl) {
      paginationEl.addEventListener('click', (event) => {
        const link = event.target.closest('[data-archive-page]');
        if (!link || link.getAttribute('aria-disabled') === 'true') return;
        if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || event.button !== 0) return;
        event.preventDefault();
        const targetPage = Number.parseInt(link.getAttribute('data-archive-page') || '', 10);
        if (!Number.isFinite(targetPage) || targetPage < 1 || targetPage === ARCHIVE_STATE.page) return;
        ARCHIVE_STATE.page = targetPage;
        renderArchiveCatalog({ syncUrl: true, shouldScroll: true });
      });
    }

    const productsContainer = document.getElementById('products-grid-container');
    if (productsContainer) {
      productsContainer.addEventListener('click', (event) => {
        const resetBtn = event.target.closest('[data-archive-reset-filters]');
        if (!resetBtn) return;
        ARCHIVE_STATE.stock = 'all';
        ARCHIVE_STATE.year = 'all';
        ARCHIVE_STATE.page = 1;
        renderArchiveCatalog({ syncUrl: true, shouldScroll: false });
      });
    }
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function setupAccessibleFormValidation(form) {
    if (!form) return;

    const linkError = (el, shown) => {
      const errorId = el.dataset.error;
      if (!errorId) return;
      const ids = (el.getAttribute('aria-describedby') || '').split(/\s+/).filter(id => id && id !== errorId);
      if (shown) ids.push(errorId);
      if (ids.length) el.setAttribute('aria-describedby', ids.join(' '));
      else el.removeAttribute('aria-describedby');
    };

    let announcer = document.getElementById('ab-form-announcer');
    if (!announcer) {
      announcer = document.createElement('div');
      announcer.id = 'ab-form-announcer';
      announcer.setAttribute('aria-live', 'polite');
      announcer.classList.add('visually-hidden');
      document.body.append(announcer);
    }
    let announceTimer;
    let announcedField;

    const spokenText = (node) => {
      const copy = node.cloneNode(true);
      copy.querySelectorAll('[aria-hidden="true"]').forEach(n => n.remove());
      copy.querySelectorAll('[role="img"][aria-label]').forEach(n => n.replaceWith(`${n.getAttribute('aria-label')}: `));
      return copy.textContent.replace(/\s+/g, ' ').trim();
    };

    const announceError = (el) => {
      const error = document.getElementById(el.dataset.error);
      if (!error) return;
      const label = el.labels?.[0] ? `${spokenText(el.labels[0])}: ` : '';
      clearTimeout(announceTimer);
      announcer.textContent = '';
      announcedField = el;
      announceTimer = setTimeout(() => {
        announcer.textContent = label + spokenText(error);
      }, 500);
    };

    const supportsUserInvalid = typeof CSS !== 'undefined' && CSS.supports('selector(:user-invalid)');
    const flagged = new WeakSet();
    const announced = new WeakSet();
    const dirtyState = new WeakMap();

    const syncAria = (el, announce = false) => {
      if (!el.matches?.('input, select, textarea')) return;
      const invalid = supportsUserInvalid
        ? el.matches(':user-invalid')
        : (dirtyState.get(el)?.hasInteracted && dirtyState.get(el)?.hasBlurred && !el.validity.valid);

      if (!supportsUserInvalid && dirtyState.get(el)?.hasBlurred) {
        el.classList.toggle('user-invalid-fallback', !el.validity.valid);
      }

      if (invalid) {
        if (announce && !announced.has(el)) {
          announceError(el);
          announced.add(el);
        }
        el.setAttribute('aria-invalid', 'true');
        linkError(el, true);
        flagged.add(el);
      } else if (flagged.has(el) || el.getAttribute('aria-invalid') !== 'true') {
        el.setAttribute('aria-invalid', 'false');
        linkError(el, false);
        flagged.delete(el);
        announced.delete(el);
        if (announcedField === el) {
          clearTimeout(announceTimer);
          announcer.textContent = '';
        }
      }
    };

    form.querySelectorAll('input, select, textarea').forEach(el => syncAria(el));

    form.addEventListener('blur', (e) => {
      const st = dirtyState.get(e.target) || { hasInteracted: false, hasBlurred: false };
      st.hasBlurred = true;
      dirtyState.set(e.target, st);
      syncAria(e.target, true);
    }, true);

    form.addEventListener('input', (e) => {
      const st = dirtyState.get(e.target) || { hasInteracted: false, hasBlurred: false };
      st.hasInteracted = true;
      dirtyState.set(e.target, st);
      if (e.target.hasAttribute('aria-invalid')) syncAria(e.target);
    });

    form.addEventListener('change', (e) => {
      const st = dirtyState.get(e.target) || { hasInteracted: false, hasBlurred: false };
      st.hasInteracted = true;
      dirtyState.set(e.target, st);
      syncAria(e.target, true);
    }, true);

    form.addEventListener('invalid', (e) => {
      dirtyState.set(e.target, { hasInteracted: true, hasBlurred: true });
      announced.add(e.target);
      syncAria(e.target);
    }, true);

    form.addEventListener('reset', () => {
      setTimeout(() => {
        [...form.elements].forEach(el => {
          dirtyState.delete(el);
          el.classList.remove('user-invalid-fallback');
          syncAria(el);
        });
      });
    }, true);
  }

  function initEventsPage() {
    const eventsGrid = document.getElementById('events-grid');
    const eventForm = document.getElementById('event-submit-form');
    if (!eventsGrid && !eventForm) return;

    const stateFilter = document.getElementById('event-state-filter');
    const statusFilter = document.getElementById('event-status-filter');
    const filterForm = document.getElementById('events-filter-form');

    if (filterForm) {
      if (stateFilter) stateFilter.addEventListener('change', () => filterForm.submit());
      if (statusFilter) statusFilter.addEventListener('change', () => filterForm.submit());
    }

    // Lightbox do Flyer via <dialog>
    const flyerDialog = document.getElementById('flyer-dialog');
    const flyerDialogImg = document.getElementById('flyer-dialog-img');
    const flyerDialogTitle = document.getElementById('flyer-dialog-title');
    const flyerDialogClose = document.getElementById('flyer-dialog-close');

    if (eventsGrid && flyerDialog && flyerDialogImg && flyerDialogTitle) {
      eventsGrid.addEventListener('click', (e) => {
        const btn = e.target.closest('.event-flyer-btn');
        if (!btn) return;
        flyerDialogImg.src = btn.dataset.flyerSrc || '';
        flyerDialogImg.alt = `Flyer ampliado: ${btn.dataset.flyerTitle || ''}`;
        flyerDialogTitle.textContent = btn.dataset.flyerTitle || 'Flyer do Evento';
        if (typeof flyerDialog.showModal === 'function') {
          flyerDialog.showModal();
        }
      });
    }

    if (flyerDialogClose && flyerDialog) {
      flyerDialogClose.addEventListener('click', () => flyerDialog.close());
      flyerDialog.addEventListener('click', (e) => {
        if (e.target === flyerDialog) flyerDialog.close();
      });
    }

    // Preview do flyer no formulário
    const flyerInput = document.getElementById('ev-flyer');
    const previewWrap = document.getElementById('ev-flyer-preview-wrap');
    const previewImg = document.getElementById('ev-flyer-preview');

    if (flyerInput && previewWrap && previewImg) {
      flyerInput.addEventListener('change', () => {
        const file = flyerInput.files?.[0];
        if (!file) {
          previewWrap.hidden = true;
          previewImg.src = '';
          return;
        }
        const reader = new FileReader();
        reader.onload = () => {
          previewImg.src = reader.result;
          previewWrap.hidden = false;
        };
        reader.readAsDataURL(file);
      });
    }

    // Validação acessível mantendo envio real (multipart/form-data + CSRF) ao backend
    if (eventForm) {
      setupAccessibleFormValidation(eventForm);

      eventForm.addEventListener('submit', (e) => {
        if (!eventForm.checkValidity()) {
          e.preventDefault();
          const firstInvalid = eventForm.querySelector(':invalid');
          if (firstInvalid) firstInvalid.focus();
        }
      });
    }
  }

  // --- ETAPA 5: PÁGINA INDIQUE UMA HORDA (indique.html) ---
  let lastBandCheckResult = null;

  function syncIndiqueI18nDynamic() {
    const isEn = STATE.lang === 'en';
    const countEl = document.getElementById('indicated-bands-count');
    if (countEl && countEl.dataset.count !== undefined) {
      const n = Number(countEl.dataset.count || 0);
      if (isEn) {
        countEl.textContent = n === 1
          ? '1 horde approved on the zine radar.'
          : `${n} hordes approved on the zine radar.`;
      } else {
        countEl.textContent = n === 1
          ? '1 horda aprovada no radar do zine.'
          : `${n} hordas aprovadas no radar do zine.`;
      }
    }

    document.querySelectorAll('.band-status-pill[data-pt][data-en]').forEach(pill => {
      pill.textContent = isEn ? pill.dataset.en : pill.dataset.pt;
    });

    const alertTextEl = document.getElementById('band-check-alert-text');
    if (alertTextEl && alertTextEl.dataset.pt && alertTextEl.dataset.en) {
      alertTextEl.textContent = isEn ? alertTextEl.dataset.en : alertTextEl.dataset.pt;
    }

    document.querySelectorAll('#band-check-alert-links .band-check-edition-link[data-num]').forEach(link => {
      const num = link.dataset.num;
      link.textContent = isEn ? `View Issue #${num}` : `Ver Edição #${num}`;
    });
  }

  function applyBandVerificationUI(result) {
    lastBandCheckResult = result;
    const alertBox = document.getElementById('band-check-alert');
    const alertText = document.getElementById('band-check-alert-text');
    const alertLinks = document.getElementById('band-check-alert-links');
    const homonymBox = document.getElementById('band-homonym-box');
    const homonymConfirm = document.getElementById('band-homonym-confirm');
    const homonymNotes = document.getElementById('band-homonym-notes');

    if (!alertBox || !alertText || !homonymBox) return;

    if (!result || result.situacao === 'DISPONIVEL') {
      alertBox.hidden = true;
      alertBox.classList.remove('is-interviewed', 'is-indicated');
      alertText.textContent = '';
      delete alertText.dataset.pt;
      delete alertText.dataset.en;
      if (alertLinks) {
        alertLinks.innerHTML = '';
        alertLinks.hidden = true;
      }
      homonymBox.hidden = true;
      if (homonymConfirm) homonymConfirm.required = false;
      if (homonymNotes) homonymNotes.required = false;
      return;
    }

    const isEn = STATE.lang === 'en';
    alertBox.hidden = false;
    alertBox.classList.toggle('is-interviewed', result.situacao === 'JA_ENTREVISTADA');
    alertBox.classList.toggle('is-indicated', result.situacao !== 'JA_ENTREVISTADA');
    alertText.dataset.pt = result.mensagemPt || '';
    alertText.dataset.en = result.mensagemEn || '';
    alertText.textContent = isEn ? (result.mensagemEn || result.mensagemPt || '') : (result.mensagemPt || '');

    if (alertLinks) {
      alertLinks.innerHTML = '';
      if (Array.isArray(result.edicoes) && result.edicoes.length > 0) {
        result.edicoes.forEach(ed => {
          const a = document.createElement('a');
          a.href = ed.url;
          a.className = 'band-check-edition-link';
          a.dataset.num = String(ed.numeroEdicao);
          a.textContent = isEn ? `View Issue #${ed.numeroEdicao}` : `Ver Edição #${ed.numeroEdicao}`;
          alertLinks.appendChild(a);
        });
        alertLinks.hidden = false;
      } else {
        alertLinks.hidden = true;
      }
    }

    homonymBox.hidden = false;
    if (homonymConfirm) homonymConfirm.required = true;
    if (homonymNotes) homonymNotes.required = true;
  }

  function initIndiquePage() {
    const form = document.getElementById('band-suggest-form');
    if (!form) return;

    syncIndiqueI18nDynamic();
    document.querySelectorAll('.lang-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        setTimeout(syncIndiqueI18nDynamic, 0);
      });
    });

    const feedbackEl = document.getElementById('band-submit-feedback');
    const nameInput = document.getElementById('band-name');
    const countryInput = document.getElementById('band-country');
    const homonymBox = document.getElementById('band-homonym-box');
    const homonymConfirm = document.getElementById('band-homonym-confirm');
    const homonymNotes = document.getElementById('band-homonym-notes');

    if (homonymBox && !homonymBox.hidden) {
      if (homonymConfirm) homonymConfirm.required = true;
      if (homonymNotes) homonymNotes.required = true;
    }

    setupAccessibleFormValidation(form);

    let checkTimer = null;
    let checkAbortController = null;

    const triggerVerification = () => {
      const nome = nameInput ? nameInput.value.trim() : '';
      const pais = countryInput ? countryInput.value.trim() : '';

      if (feedbackEl && feedbackEl.classList.contains('is-error')) {
        feedbackEl.hidden = true;
        feedbackEl.classList.remove('is-error');
        feedbackEl.textContent = '';
      }

      if (nome.length < 2 || pais.length < 2) {
        applyBandVerificationUI(null);
        return;
      }

      clearTimeout(checkTimer);
      checkTimer = setTimeout(async () => {
        if (checkAbortController) checkAbortController.abort();
        checkAbortController = new AbortController();
        try {
          const url = `/api/indicacoes/verificar?nome=${encodeURIComponent(nome)}&pais=${encodeURIComponent(pais)}`;
          const resp = await fetch(url, { signal: checkAbortController.signal });
          if (!resp.ok) return;
          const data = await resp.json();
          applyBandVerificationUI(data);
        } catch (err) {
          if (err && err.name !== 'AbortError') {
            // Ignora falha transitória de rede na checagem auxiliar
          }
        }
      }, 350);
    };

    if (nameInput) nameInput.addEventListener('input', triggerVerification);
    if (countryInput) {
      countryInput.addEventListener('input', triggerVerification);
      countryInput.addEventListener('change', triggerVerification);
    }

    form.addEventListener('submit', (e) => {
      const hasConflict = lastBandCheckResult && lastBandCheckResult.situacao !== 'DISPONIVEL';
      if (hasConflict || (homonymBox && !homonymBox.hidden)) {
        if (homonymConfirm) homonymConfirm.required = true;
        if (homonymNotes) homonymNotes.required = true;
      }

      if (!form.checkValidity()) {
        e.preventDefault();
        const firstInvalid = form.querySelector(':invalid');
        if (firstInvalid) firstInvalid.focus();
      }
    });
  }

  // --- ETAPA 8: PÁGINA DA EDIÇÃO (TEMPLATE BASE PARA BACKEND — EDIÇÃO #58) ---
  let editionPageState = {
    edition: null,
    photos: [],
    activeIndex: 0,
    listenersBound: false
  };

  function extractYoutubeVideoId(urlOrId) {
    if (!urlOrId) return '';
    const trimmed = String(urlOrId).trim();
    if (/^[a-zA-Z0-9_-]{11}$/.test(trimmed)) return trimmed;
    try {
      const parsed = new URL(trimmed);
      if (parsed.hostname.includes('youtu.be')) {
        return parsed.pathname.replace(/^\/+/, '').split('/')[0] || '';
      }
      if (parsed.searchParams.has('v')) {
        return parsed.searchParams.get('v') || '';
      }
      const match = parsed.pathname.match(/\/(?:embed|shorts|live)\/([a-zA-Z0-9_-]{11})/);
      if (match) return match[1];
    } catch (_) {
      return '';
    }
    return '';
  }

  function getStockPresentation(edition, isPt) {
    const status = edition.stockStatus || (edition.inStock ? 'available' : 'soldout');
    if (status === 'soldout' || !edition.inStock) {
      return {
        status: 'soldout',
        className: 'is-soldout',
        icon: 'fa-solid fa-skull',
        badgeText: isPt ? 'Esgotada' : 'Sold Out',
        inlineText: isPt ? 'Tiragem esgotada' : 'Print run sold out'
      };
    }
    if (status === 'low') {
      return {
        status: 'low',
        className: 'is-low',
        icon: 'fa-solid fa-fire',
        badgeText: isPt ? 'Últimas unidades' : 'Last copies',
        inlineText: isPt ? 'Últimas unidades em estoque' : 'Last copies in stock'
      };
    }
    return {
      status: 'available',
      className: 'is-available',
      icon: 'fa-solid fa-circle-check',
      badgeText: isPt ? 'Disponível' : 'Available',
      inlineText: isPt ? 'Disponível em estoque' : 'In stock & ready to ship'
    };
  }

  function updateEditionGalleryView(index) {
    const { photos, edition } = editionPageState;
    if (!photos.length) return;
    const safeIndex = ((index % photos.length) + photos.length) % photos.length;
    editionPageState.activeIndex = safeIndex;
    const current = photos[safeIndex];

    const mainPhoto = document.getElementById('edition-main-photo');
    const captionEl = document.getElementById('edition-photo-caption');
    const counterEl = document.getElementById('edition-photo-counter');
    const thumbsGrid = document.getElementById('edition-thumbs-grid');

    if (mainPhoto) {
      mainPhoto.src = current.src;
      mainPhoto.alt = current.caption || (edition ? edition.title : '');
    }
    if (captionEl) captionEl.textContent = current.caption;
    if (counterEl) counterEl.textContent = `${safeIndex + 1} / ${photos.length}`;

    if (thumbsGrid) {
      thumbsGrid.querySelectorAll('.edition-thumb-btn').forEach((btn, idx) => {
        const isActive = idx === safeIndex;
        btn.classList.toggle('is-active', isActive);
        btn.setAttribute('aria-pressed', isActive ? 'true' : 'false');
      });
    }

    // Sincroniza lightbox caso esteja aberto
    const lightboxImg = document.getElementById('edition-lightbox-img');
    const lightboxCaption = document.getElementById('edition-lightbox-caption');
    const lightboxCounter = document.getElementById('edition-lightbox-counter');
    const lightboxTitle = document.getElementById('edition-lightbox-title');
    if (lightboxImg) {
      lightboxImg.src = current.src;
      lightboxImg.alt = current.caption || (edition ? edition.title : '');
    }
    if (lightboxCaption) lightboxCaption.textContent = current.caption;
    if (lightboxCounter) lightboxCounter.textContent = `${safeIndex + 1} / ${photos.length}`;
    if (lightboxTitle && edition) lightboxTitle.textContent = edition.title;
  }

  function renderEditionDetailPage() {
    if (!document.body.classList.contains('page-edicao')) return;

    const serverEdition = getServerEditionData();
    if (!serverEdition) return;

    const isPt = serverEdition.editionLang === 'pt';
    editionPageState.edition = serverEdition;

    const coverCaption = isPt
      ? `Capa oficial — ${serverEdition.title}`
      : `Official cover — ${serverEdition.title}`;
    const extras = Array.isArray(serverEdition.extraPhotos) ? serverEdition.extraPhotos.slice(0, 5) : [];
    editionPageState.photos = [
      { src: serverEdition.cover, caption: coverCaption, isCover: true },
      ...extras.map((item, i) => ({
        src: typeof item === 'string' ? item : item.src,
        caption: (typeof item === 'object' && item && item.caption)
          ? item.caption
          : (isPt ? `Foto extra ${i + 1} — ${serverEdition.title}` : `Extra photo ${i + 1} — ${serverEdition.title}`),
        isCover: false
      }))
    ];
    editionPageState.activeIndex = 0;

    // Atualiza links de compartilhamento com a URL canônica atual
    const currentUrl = window.location.href;
    const shareText = isPt
      ? `Confira ${serverEdition.title} — Armamento Bélico Zine:`
      : `Check out ${serverEdition.title} — Armamento Bélico Zine:`;

    const waShare = document.getElementById('edition-share-whatsapp');
    const fbShare = document.getElementById('edition-share-facebook');
    const xShare = document.getElementById('edition-share-x');
    if (waShare) waShare.href = `https://wa.me/?text=${encodeURIComponent(`${shareText} ${currentUrl}`)}`;
    if (fbShare) fbShare.href = `https://www.facebook.com/sharer/sharer.php?u=${encodeURIComponent(currentUrl)}`;
    if (xShare) xShare.href = `https://twitter.com/intent/tweet?text=${encodeURIComponent(shareText)}&url=${encodeURIComponent(currentUrl)}`;

    updateSingleLangNotice(serverEdition, STATE.lang);
    setupYoutubeFacades(document.getElementById('edition-video-player-slot') || document);
  }

  function initEditionDetailPage() {
    if (!document.body.classList.contains('page-edicao')) return;

    renderEditionDetailPage();

    if (editionPageState.listenersBound) return;
    editionPageState.listenersBound = true;

    // Troca de imagem ao clicar nas miniaturas
    const thumbsGrid = document.getElementById('edition-thumbs-grid');
    if (thumbsGrid) {
      thumbsGrid.addEventListener('click', (e) => {
        const btn = e.target.closest('.edition-thumb-btn');
        if (!btn) return;
        const idx = Number(btn.dataset.photoIndex || 0);
        updateEditionGalleryView(idx);
      });
    }

    // Lightbox nativo via <dialog>
    const mainPhotoBtn = document.getElementById('edition-main-photo-btn');
    const lightboxDialog = document.getElementById('edition-lightbox-dialog');
    const lightboxClose = document.getElementById('edition-lightbox-close');
    const lightboxPrev = document.getElementById('edition-lightbox-prev');
    const lightboxNext = document.getElementById('edition-lightbox-next');

    if (mainPhotoBtn && lightboxDialog) {
      mainPhotoBtn.addEventListener('click', () => {
        updateEditionGalleryView(editionPageState.activeIndex);
        if (typeof lightboxDialog.showModal === 'function') {
          lightboxDialog.showModal();
        }
      });
    }

    if (lightboxClose && lightboxDialog) {
      lightboxClose.addEventListener('click', () => lightboxDialog.close());
    }
    if (lightboxPrev) {
      lightboxPrev.addEventListener('click', () => updateEditionGalleryView(editionPageState.activeIndex - 1));
    }
    if (lightboxNext) {
      lightboxNext.addEventListener('click', () => updateEditionGalleryView(editionPageState.activeIndex + 1));
    }

    // Navegação por setas do teclado enquanto o lightbox estiver aberto
    if (lightboxDialog) {
      lightboxDialog.addEventListener('keydown', (e) => {
        if (!lightboxDialog.open) return;
        if (e.key === 'ArrowLeft') {
          e.preventDefault();
          updateEditionGalleryView(editionPageState.activeIndex - 1);
        } else if (e.key === 'ArrowRight') {
          e.preventDefault();
          updateEditionGalleryView(editionPageState.activeIndex + 1);
        }
      });

      // Fallback de light-dismiss para navegadores sem suporte a <dialog closedby="any"> (ex: Safari)
      if (!('closedBy' in HTMLDialogElement.prototype)) {
        const isOutsideDialog = (e, dialog) => {
          const r = dialog.getBoundingClientRect();
          return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
        };
        let pressedOutside = false;
        lightboxDialog.addEventListener('pointerdown', (e) => {
          pressedOutside = isOutsideDialog(e, lightboxDialog);
        });
        lightboxDialog.addEventListener('pointerup', (e) => {
          if (pressedOutside && isOutsideDialog(e, lightboxDialog)) {
            lightboxDialog.close();
          }
          pressedOutside = false;
        });
      }
    }

    // Botão Comprar (adiciona edição ativa ao carrinho)
    const buyBtn = document.getElementById('edition-btn-buy');
    if (buyBtn) {
      buyBtn.addEventListener('click', () => {
        if (editionPageState.edition && !buyBtn.disabled) {
          addToCart(editionPageState.edition.id);
        }
      });
    }

    // Botão Copiar Link
    const copyBtn = document.getElementById('edition-copy-link-btn');
    const copyLabel = document.getElementById('edition-copy-link-label');
    let copyResetTimer;

    if (copyBtn) {
      copyBtn.addEventListener('click', async () => {
        const urlToCopy = window.location.href;
        let copied = false;

        if (navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
          try {
            await navigator.clipboard.writeText(urlToCopy);
            copied = true;
          } catch (_) {
            copied = false;
          }
        }

        if (!copied) {
          try {
            const tempInput = document.createElement('textarea');
            tempInput.value = urlToCopy;
            tempInput.setAttribute('readonly', '');
            tempInput.style.position = 'fixed';
            tempInput.style.opacity = '0';
            document.body.appendChild(tempInput);
            tempInput.select();
            copied = document.execCommand('copy');
            tempInput.remove();
          } catch (_) {
            copied = false;
          }
        }

        const isPt = STATE.lang === 'pt';
        if (copied) {
          showToast(isPt ? 'Link da edição copiado!' : 'Issue link copied!');
          if (copyLabel) {
            copyLabel.textContent = isPt ? 'Link copiado!' : 'Link copied!';
            clearTimeout(copyResetTimer);
            copyResetTimer = setTimeout(() => {
              copyLabel.textContent = TRANSLATIONS[STATE.lang].edition_copy_link;
            }, 2500);
          }
        } else {
          showToast(isPt ? 'Não foi possível copiar o link.' : 'Could not copy link.');
        }
      });
    }
  }

  // --- FACADE DE VÍDEO DO YOUTUBE (EVITA FOCO/SCROLL AUTOMÁTICO NO LOAD) ---
  function setupYoutubeFacades(root = document) {
    root.querySelectorAll('.youtube-video-container[data-youtube-id]').forEach(container => {
      if (container.dataset.facadeBound === 'true') return;
      const btn = container.querySelector('.youtube-facade-btn');
      if (!btn) return;
      container.dataset.facadeBound = 'true';

      btn.addEventListener('click', () => {
        const videoId = container.getAttribute('data-youtube-id');
        const title = container.getAttribute('data-youtube-title') || 'YouTube Video';
        if (!videoId) return;

        const iframe = document.createElement('iframe');
        iframe.src = `https://www.youtube.com/embed/${encodeURIComponent(videoId)}?autoplay=1`;
        iframe.title = title;
        iframe.allow = 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share';
        iframe.referrerPolicy = 'strict-origin-when-cross-origin';
        iframe.allowFullscreen = true;

        container.replaceChildren(iframe);
      }, { once: true });
    });
  }

  // --- NAVEGAÇÃO RESPONSIVA (POPOVER NATIVO + MEDIÇÃO DINÂMICA SEM BREAKPOINT FIXO) ---
  let syncResponsiveNavLayout = null;

  function isPopoverOpen(el) {
    try {
      return el.matches(':popover-open') || el.classList.contains(':popover-open');
    } catch {
      return el.classList.contains(':popover-open');
    }
  }

  function initResponsiveNavigation() {
    // Polyfill condicional apenas quando o navegador não suporta Popover API nativamente
    if (typeof HTMLElement !== 'undefined' && !Object.hasOwn(HTMLElement.prototype, 'popover')) {
      const polyfillScript = document.createElement('script');
      polyfillScript.src = 'https://unpkg.com/@oddbird/popover-polyfill@latest/dist/popover.min.js';
      polyfillScript.defer = true;
      document.head.appendChild(polyfillScript);
    }

    const siteHeader = document.querySelector('.site-header');
    const headerContainer = siteHeader ? siteHeader.querySelector('.header-container') : null;
    const navList = document.getElementById('nav-list');
    const mobileToggle = document.getElementById('mobile-toggle');

    if (!siteHeader || !headerContainer || !navList || !mobileToggle) return;

    let lastHeaderWidth = 0;
    let rafId = 0;

    function updateToggleState(open) {
      mobileToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
      const isPt = STATE.lang === 'pt';
      mobileToggle.setAttribute(
        'aria-label',
        open ? (isPt ? 'Fechar Menu' : 'Close Menu') : (isPt ? 'Abrir Menu' : 'Open Menu')
      );
      const icon = mobileToggle.querySelector('i');
      if (icon) {
        icon.classList.toggle('fa-bars', !open);
        icon.classList.toggle('fa-xmark', open);
      }
    }

    function updateHeaderHeightFallback() {
      const rect = siteHeader.getBoundingClientRect();
      if (rect.height > 0) {
        siteHeader.style.setProperty('--header-height', `${Math.ceil(rect.height)}px`);
      }
    }

    syncResponsiveNavLayout = function (force = false) {
      const currentWidth = siteHeader.clientWidth;
      const isCurrentlyWide = siteHeader.classList.contains('is-wide');

      // Enquanto colapsado, evita re-medição ao encolher (previne layout thrashing)
      if (!force && !isCurrentlyWide && currentWidth <= lastHeaderWidth) {
        updateHeaderHeightFallback();
        lastHeaderWidth = currentWidth;
        return;
      }

      const wasOpen = !isCurrentlyWide && isPopoverOpen(navList);

      siteHeader.classList.add('is-measuring');
      navList.removeAttribute('popover');
      siteHeader.classList.add('is-wide');

      // Compara largura natural dos filhos com o espaço disponível no header
      const fitsInline = headerContainer.scrollWidth <= headerContainer.clientWidth;

      if (fitsInline) {
        siteHeader.classList.add('is-wide');
        navList.removeAttribute('popover');
        updateToggleState(false);
      } else {
        siteHeader.classList.remove('is-wide');
        navList.setAttribute('popover', 'auto');
        updateHeaderHeightFallback();

        if (wasOpen && typeof navList.showPopover === 'function') {
          try {
            navList.showPopover();
          } catch {
            // Ignora caso o popover já esteja aberto ou ainda carregando polyfill
          }
        }
        updateToggleState(isPopoverOpen(navList));
      }

      lastHeaderWidth = currentWidth;

      if (rafId) cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(() => {
        siteHeader.classList.remove('is-measuring');
      });
    };

    navList.addEventListener('toggle', (event) => {
      const isOpen = event.newState ? event.newState === 'open' : isPopoverOpen(navList);
      updateToggleState(isOpen);
    });

    if (typeof ResizeObserver !== 'undefined') {
      const navObserver = new ResizeObserver(() => {
        syncResponsiveNavLayout(false);
      });
      navObserver.observe(siteHeader);
      navObserver.observe(navList);
    } else {
      window.addEventListener('resize', () => syncResponsiveNavLayout(true));
    }

    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(() => syncResponsiveNavLayout(true));
    }

    syncResponsiveNavLayout(true);
  }

  // --- DESTAQUE DINÂMICO DO ITEM ATIVO NO MENU DE NAVEGAÇÃO ---
  function normalizeNavPath(pathname) {
    let normalized = (pathname || '/').trim().toLowerCase();
    normalized = normalized.replace(/\/+$/, '') || '/';
    if (normalized === '/index.html') return '/';
    if (normalized.endsWith('.html')) {
      normalized = normalized.slice(0, -5) || '/';
    }
    return normalized;
  }

  function updateActiveNavLink() {
    const navLinks = document.querySelectorAll('#main-nav .nav-link');
    if (!navLinks.length) return;

    const currentPath = normalizeNavPath(window.location.pathname);

    let bestMatch = null;
    let bestMatchLength = -1;

    navLinks.forEach(link => {
      const href = link.getAttribute('href');
      if (!href || href.startsWith('#') || href.startsWith('javascript:')) return;

      let linkPath;
      try {
        linkPath = normalizeNavPath(new URL(link.href, window.location.origin).pathname);
      } catch (_) {
        return;
      }

      const isExactMatch = currentPath === linkPath;
      const isNestedMatch = linkPath !== '/' && currentPath.startsWith(`${linkPath}/`);

      if ((isExactMatch || isNestedMatch) && linkPath.length > bestMatchLength) {
        bestMatch = link;
        bestMatchLength = linkPath.length;
      }
    });

    navLinks.forEach(link => {
      const isActive = link === bestMatch;
      link.classList.toggle('active', isActive);
      if (isActive) {
        link.setAttribute('aria-current', 'page');
      } else {
        link.removeAttribute('aria-current');
      }
    });
  }

  // --- MODAL DE LOGIN ADMINISTRATIVO ---
  function initAdminLoginModal() {
    const dialog = document.getElementById('admin-login-dialog');
    if (!dialog) return;

    // Fallback de light-dismiss para navegadores sem suporte a closedby="any"
    if (!('closedBy' in HTMLDialogElement.prototype)) {
      const isOutside = (event) => {
        const rect = dialog.getBoundingClientRect();
        return (
          event.clientX < rect.left ||
          event.clientX > rect.right ||
          event.clientY < rect.top ||
          event.clientY > rect.bottom
        );
      };
      let pressedOutside = false;
      dialog.addEventListener('pointerdown', (event) => {
        pressedOutside = isOutside(event);
      });
      dialog.addEventListener('pointerup', (event) => {
        if (pressedOutside && isOutside(event)) {
          dialog.close();
        }
      });
    }

    // Toggle de visualização de senha
    const passwordInput = document.getElementById('admin-password');
    const passwordToggle = document.getElementById('admin-password-toggle');
    if (passwordInput && passwordToggle) {
      passwordToggle.addEventListener('click', () => {
        const showing = passwordInput.type === 'text';
        passwordInput.type = showing ? 'password' : 'text';
        passwordToggle.setAttribute('aria-pressed', String(!showing));
        passwordToggle.setAttribute('aria-label', showing ? 'Mostrar senha' : 'Ocultar senha');
        const icon = passwordToggle.querySelector('i');
        if (icon) {
          icon.classList.toggle('fa-eye', showing);
          icon.classList.toggle('fa-eye-slash', !showing);
        }
      });
    }

    // Abre automaticamente o modal ao ser redirecionado de /admin ou após erro de login
    const params = new URLSearchParams(window.location.search);
    if (params.has('login') || params.has('loginError')) {
      if (!dialog.open && typeof dialog.showModal === 'function') {
        dialog.showModal();
      }
      params.delete('login');
      params.delete('loginError');
      const nextSearch = params.toString();
      const nextUrl = window.location.pathname + (nextSearch ? `?${nextSearch}` : '') + window.location.hash;
      window.history.replaceState({}, '', nextUrl);
    }
  }

  // --- ASSINATURA EM ETAPAS (assinatura.html) ---
  function initSubscriptionPage() {
    const form = document.getElementById('subscription-form');
    if (!form) return;

    const step1 = document.getElementById('sub-step-1');
    const step2 = document.getElementById('sub-step-2');
    const step3 = document.getElementById('sub-step-3');
    const termsCheck = document.getElementById('sub-terms-check');
    const paymentRadios = Array.from(form.querySelectorAll('input[name="sub_payment"]'));
    const addressInputs = Array.from(form.querySelectorAll('.sub-addr'));
    const next1Btn = document.getElementById('sub-next-1');
    const prev2Btn = document.getElementById('sub-prev-2');
    const next2Btn = document.getElementById('sub-next-2');
    const prev3Btn = document.getElementById('sub-prev-3');
    const submitBtn = document.getElementById('sub-submit-btn');
    const confirmArea = document.getElementById('sub-confirm-area');
    const formArea = document.getElementById('subscription-form-area');
    const stepIndicators = Array.from(document.querySelectorAll('#sub-steps-indicator li[data-step-ind]'));

    if (!step1 || !step2 || !step3 || !termsCheck) return;

    const steps = { 1: step1, 2: step2, 3: step3 };
    let currentStep = 1;

    const isStep1Complete = () => Boolean(termsCheck.checked);
    const getSelectedPayment = () => {
      const checked = paymentRadios.find(radio => radio.checked);
      return checked ? checked.value : '';
    };
    const isStep2Complete = () => isStep1Complete() && Boolean(getSelectedPayment());
    const isStep3Complete = () => isStep2Complete() && addressInputs.every(input => input.value.trim().length > 0);

    const getMaxUnlockedStep = () => {
      if (!isStep1Complete()) return 1;
      if (!isStep2Complete()) return 2;
      return 3;
    };

    const syncSteps = (shouldFocus = false) => {
      const step1Done = isStep1Complete();
      const step2Done = isStep2Complete();
      const step3Done = isStep3Complete();
      const maxUnlocked = getMaxUnlockedStep();

      if (currentStep > maxUnlocked) {
        currentStep = maxUnlocked;
      }

      step2.disabled = !step1Done;
      step2.classList.toggle('is-locked', !step1Done);

      step3.disabled = !step2Done;
      step3.classList.toggle('is-locked', !step2Done);

      Object.entries(steps).forEach(([numStr, fieldset]) => {
        const stepNum = Number(numStr);
        fieldset.hidden = stepNum !== currentStep;
      });

      if (next1Btn) next1Btn.disabled = !step1Done;
      if (next2Btn) next2Btn.disabled = !step2Done;
      if (submitBtn) submitBtn.disabled = !step3Done;

      stepIndicators.forEach(li => {
        const stepNum = Number(li.dataset.stepInd);
        const unlocked = stepNum <= maxUnlocked;
        const isActive = stepNum === currentStep;
        const isCompleted =
          (stepNum === 1 && step1Done && !isActive) ||
          (stepNum === 2 && step2Done && !isActive) ||
          (stepNum === 3 && step3Done && !isActive);

        li.classList.toggle('active', isActive);
        li.classList.toggle('is-completed', isCompleted);
        li.classList.toggle('is-locked', !unlocked);

        const tabBtn = li.querySelector('.sub-step-tab');
        if (tabBtn) {
          tabBtn.disabled = !unlocked;
          if (isActive) {
            tabBtn.setAttribute('aria-current', 'step');
          } else {
            tabBtn.removeAttribute('aria-current');
          }
        }
      });

      if (shouldFocus) {
        const activeFieldset = steps[currentStep];
        if (activeFieldset) {
          const firstControl = activeFieldset.querySelector('input:not([disabled]), button:not([disabled])');
          if (firstControl) {
            firstControl.focus({ preventScroll: true });
          }
        }
        if (formArea && typeof formArea.scrollIntoView === 'function') {
          formArea.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
      }
    };

    termsCheck.addEventListener('change', () => syncSteps(false));
    paymentRadios.forEach(radio => {
      radio.addEventListener('change', () => syncSteps(false));
    });
    addressInputs.forEach(input => {
      input.addEventListener('input', () => syncSteps(false));
    });

    if (next1Btn) {
      next1Btn.addEventListener('click', () => {
        if (!isStep1Complete()) return;
        currentStep = 2;
        syncSteps(true);
      });
    }

    if (prev2Btn) {
      prev2Btn.addEventListener('click', () => {
        currentStep = 1;
        syncSteps(true);
      });
    }

    if (next2Btn) {
      next2Btn.addEventListener('click', () => {
        if (!isStep2Complete()) return;
        currentStep = 3;
        syncSteps(true);
      });
    }

    if (prev3Btn) {
      prev3Btn.addEventListener('click', () => {
        currentStep = 2;
        syncSteps(true);
      });
    }

    stepIndicators.forEach(li => {
      const tabBtn = li.querySelector('.sub-step-tab');
      if (!tabBtn) return;
      tabBtn.addEventListener('click', () => {
        const targetStep = Number(tabBtn.dataset.stepTarget);
        if (targetStep >= 1 && targetStep <= getMaxUnlockedStep()) {
          currentStep = targetStep;
          syncSteps(true);
        }
      });
    });

    form.addEventListener('submit', (event) => {
      event.preventDefault();
      if (!isStep3Complete()) {
        const firstEmpty = addressInputs.find(input => input.value.trim().length === 0);
        if (firstEmpty) firstEmpty.focus();
        return;
      }

      const payment = getSelectedPayment();
      const fullName = document.getElementById('sub-name')?.value.trim() || '';
      const cep = document.getElementById('sub-cep')?.value.trim() || '';
      const number = document.getElementById('sub-number')?.value.trim() || '';
      const street = document.getElementById('sub-street')?.value.trim() || '';
      const complement = document.getElementById('sub-complement')?.value.trim() || '';
      const neighborhood = document.getElementById('sub-neighborhood')?.value.trim() || '';
      const city = document.getElementById('sub-city')?.value.trim() || '';
      const state = document.getElementById('sub-state')?.value.trim() || '';

      let message = `*👺 SOLICITAÇÃO DE ASSINATURA ANUAL - ARMAMENTO BÉLICO 👺*\n\n`;
      message += `Olá! Li e estou de acordo com os termos da assinatura anual (12 meses • 4 edições trimestrais + brindes).\n\n`;
      message += `*FORMA DE PAGAMENTO:* ${payment}\n\n`;
      message += `*ENDEREÇO DE ENTREGA:*\n`;
      message += `• *Nome:* ${fullName}\n`;
      message += `• *Rua:* ${street}, nº ${number}\n`;
      if (complement) {
        message += `• *Complemento:* ${complement}\n`;
      }
      message += `• *Bairro:* ${neighborhood}\n`;
      message += `• *Cidade/UF:* ${city} - ${state}\n`;
      message += `• *CEP:* ${cep}\n`;

      const whatsappUrl = `https://wa.me/${STORE_CONFIG.whatsappNumber}?text=${encodeURIComponent(message)}`;
      window.open(whatsappUrl, '_blank');

      if (confirmArea) {
        confirmArea.replaceChildren();
        const box = document.createElement('div');
        box.className = 'sub-confirm-box';

        const heading = document.createElement('h3');
        heading.className = 'pirata-title';
        heading.textContent = 'Solicitação pronta no WhatsApp';

        const desc = document.createElement('p');
        desc.textContent = 'Caso a janela do WhatsApp não tenha aberto automaticamente, use o botão abaixo para enviar os dados ao editor.';

        const link = document.createElement('a');
        link.href = whatsappUrl;
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
        link.className = 'btn-whatsapp-checkout';
        link.textContent = 'Abrir WhatsApp novamente';

        box.append(heading, desc, link);
        confirmArea.appendChild(box);
        confirmArea.hidden = false;
      }
    });

    syncSteps(false);
  }

  // --- TELA DE ENTRADA (ENTRY GATE - PRIMEIRO ACESSO PÚBLICO) ---
  const ENTRY_GATE_STORAGE_KEY = 'ab_entry_gate_passed';

  function hasAdminLoginBypass(search) {
    const params = new URLSearchParams(search || '');
    return params.has('login') || params.has('loginError');
  }

  function readEntryGatePassed(storage) {
    try {
      return Boolean(storage && storage.getItem(ENTRY_GATE_STORAGE_KEY) === 'true');
    } catch (_err) {
      return false;
    }
  }

  function markEntryGatePassed(storage) {
    try {
      if (storage) {
        storage.setItem(ENTRY_GATE_STORAGE_KEY, 'true');
      }
    } catch (_err) {
      // Ignora erro de armazenamento bloqueado/privado sem impedir a navegação
    }
  }

  function shouldShowEntryGate({ isPassed, search }) {
    return !isPassed && !hasAdminLoginBypass(search);
  }

  let supportsDisplayTransition;
  function canTransitionDisplay() {
    if (supportsDisplayTransition !== undefined) return supportsDisplayTransition;
    if (!window.CSS || typeof window.CSS.supports !== 'function'
      || !window.CSS.supports('transition-behavior', 'allow-discrete')
      || !document.body) {
      return false;
    }
    const probe = document.createElement('div');
    probe.style.cssText = 'transition: display 1s allow-discrete !important; display: block;';
    document.body.appendChild(probe);
    getComputedStyle(probe).display;
    probe.style.display = 'none';
    supportsDisplayTransition = getComputedStyle(probe).display === 'block';
    probe.remove();
    return supportsDisplayTransition;
  }

  function supportsTopLayerExit() {
    return Boolean(window.CSS && typeof window.CSS.supports === 'function'
      && window.CSS.supports('overlay', 'auto') && canTransitionDisplay());
  }

  function closeEntryGateDialog(dialog) {
    if (!dialog) return;
    if (supportsTopLayerExit()) {
      dialog.close();
      return;
    }
    dialog.setAttribute('data-closing', '');
    const animations = typeof dialog.getAnimations === 'function'
      ? dialog.getAnimations({ subtree: true })
      : [];
    if (animations.length === 0) {
      dialog.removeAttribute('data-closing');
      dialog.close();
      return;
    }
    Promise.race([
      Promise.allSettled(animations.map((anim) => anim.finished)),
      new Promise((resolve) => window.setTimeout(resolve, 1000))
    ]).then(() => {
      if (!dialog.hasAttribute('data-closing')) return;
      dialog.removeAttribute('data-closing');
      dialog.close();
    });
  }

  function initEntryGate(initialSearch) {
    const root = document.documentElement;
    const clearPending = () => {
      if (root && root.classList) {
        root.classList.remove('entry-gate-pending');
      }
    };

    const dialog = document.getElementById('entry-gate-dialog');
    if (!dialog) {
      clearPending();
      return;
    }

    const adminDialog = document.getElementById('admin-login-dialog');
    const isAdminDialogOpen = Boolean(adminDialog && adminDialog.open);
    const shouldShow = !isAdminDialogOpen && shouldShowEntryGate({
      isPassed: readEntryGatePassed(window.localStorage),
      search: initialSearch
    });

    if (!shouldShow) {
      clearPending();
      return;
    }

    const artworkStageEl = document.getElementById('entry-gate-artwork-stage');
    const deniedArtworkEl = document.getElementById('entry-gate-artwork-denied');
    const contentEl = document.getElementById('entry-gate-content');
    const questionEl = document.getElementById('entry-gate-question');
    const actionsEl = document.getElementById('entry-gate-actions');
    const yesBtn = document.getElementById('entry-gate-yes-btn');
    const noBtn = document.getElementById('entry-gate-no-btn');
    const deniedEl = document.getElementById('entry-gate-denied');

    const markDeniedArtworkReady = () => {
      if (artworkStageEl && deniedArtworkEl && !deniedArtworkEl.hidden && deniedArtworkEl.naturalWidth > 0) {
        artworkStageEl.setAttribute('data-denied-ready', 'true');
      }
    };

    const warmDeniedArtwork = () => {
      if (!deniedArtworkEl || deniedArtworkEl.hidden) return;
      if (typeof deniedArtworkEl.decode === 'function') {
        deniedArtworkEl.decode().catch(() => {});
      }
    };

    if (deniedArtworkEl) {
      deniedArtworkEl.addEventListener('error', () => {
        deniedArtworkEl.hidden = true;
      }, { once: true });

      deniedArtworkEl.addEventListener('load', () => {
        if (artworkStageEl && artworkStageEl.getAttribute('data-state') === 'denied') {
          markDeniedArtworkReady();
        }
        warmDeniedArtwork();
      }, { once: true });
    }

    dialog.addEventListener('cancel', (event) => {
      event.preventDefault();
    });

    if (yesBtn) {
      yesBtn.addEventListener('click', () => {
        if (contentEl && typeof contentEl.getBoundingClientRect === 'function') {
          const contentHeight = contentEl.getBoundingClientRect().height;
          if (contentHeight > 0) {
            contentEl.style.minHeight = `${Math.ceil(contentHeight)}px`;
          }
        }
        if (artworkStageEl && (!deniedArtworkEl || !deniedArtworkEl.hidden)) {
          artworkStageEl.setAttribute('data-state', 'denied');
          if (deniedArtworkEl && deniedArtworkEl.complete && deniedArtworkEl.naturalWidth > 0) {
            markDeniedArtworkReady();
          }
        }
        if (deniedEl) {
          deniedEl.hidden = false;
          dialog.setAttribute('aria-labelledby', 'entry-gate-denied');
          if (typeof deniedEl.focus === 'function') {
            deniedEl.focus();
          }
        }
        if (questionEl) questionEl.hidden = true;
        yesBtn.disabled = true;
        if (noBtn) noBtn.disabled = true;
        if (actionsEl) {
          actionsEl.hidden = true;
          if (typeof actionsEl.remove === 'function') {
            actionsEl.remove();
          }
        }
      });
    }

    if (noBtn) {
      noBtn.addEventListener('click', () => {
        if (yesBtn) yesBtn.disabled = true;
        noBtn.disabled = true;
        markEntryGatePassed(window.localStorage);
        closeEntryGateDialog(dialog);
      });
    }

    if (!dialog.open) {
      if (typeof dialog.showModal === 'function') {
        dialog.showModal();
      } else {
        dialog.setAttribute('open', '');
      }
    }
    if (deniedArtworkEl && deniedArtworkEl.complete && deniedArtworkEl.naturalWidth > 0) {
      warmDeniedArtwork();
    }
    clearPending();
  }

  // --- INICIALIZAÇÃO GERAL ---
  function init() {
    // 0. Carregar configurações da loja (#store-config-data) e marcar aba ativa
    const initialSearch = window.location.search;
    STORE_CONFIG = loadStoreConfig();
    STATE.whatsappNumber = STORE_CONFIG.whatsappNumber;
    STATE.paypalBusinessEmail = STORE_CONFIG.paypal.email;

    updateActiveNavLink();
    initAdminLoginModal();
    initStoreModals();

    // 1. Configurar listeners de idioma
    document.querySelectorAll('.lang-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const selectedLang = btn.getAttribute('data-lang');
        setLanguage(selectedLang);
      });
    });

    // 2. Configurar listeners do carrinho
    const cartTrigger = document.getElementById('cart-trigger-btn');
    if (cartTrigger) {
      cartTrigger.addEventListener('click', openCartDrawer);
    }

    const cartClose = document.getElementById('cart-close-btn');
    if (cartClose) {
      cartClose.addEventListener('click', closeCartDrawer);
    }

    const cartOverlay = document.getElementById('cart-overlay');
    if (cartOverlay) {
      cartOverlay.addEventListener('click', closeCartDrawer);
    }

    document.addEventListener('click', (event) => {
      const addBtn = event.target.closest('[data-add-to-cart-id]');
      if (!addBtn) return;
      const productId = addBtn.getAttribute('data-add-to-cart-id');
      if (productId) {
        addToCart(productId);
      }
    });

    const handleReturnToTab = () => {
      if (document.visibilityState === 'hidden') return;
      if (STATE.pendingOrderConfirmation && STATE.cart.length > 0) {
        openCartDrawer();
      }
    };
    document.addEventListener('visibilitychange', handleReturnToTab);
    window.addEventListener('focus', handleReturnToTab);

    // 3. Menu Responsivo Dinâmico (Popover Nativo + Medição sem Breakpoint Fixo)
    initResponsiveNavigation();

    // 4. Injetar ano dinâmico no footer
    const yearSpan = document.getElementById('current-year-span');
    if (yearSpan) {
      yearSpan.textContent = new Date().getFullYear();
    }

    // 5. Sincronizar idioma com a edição aberta (se página pública dinâmica) e aplicar estado
    const serverEdition = getServerEditionData();
    if (serverEdition && (serverEdition.editionLang === 'pt' || serverEdition.editionLang === 'en')) {
      STATE.lang = serverEdition.editionLang;
      localStorage.setItem('ab_lang', STATE.lang);
    }
    applyLanguage(STATE.lang);
    initEntryGate(initialSearch);
    updateCartCountBadge();
    setupArchiveFilters();
    renderProducts();
    initBandInterviewSearch();
    initEventsPage();
    initIndiquePage();
    initEditionDetailPage();
    initSubscriptionPage();
    initHistoryEditionsSlider();
    setupYoutubeFacades();
  }

  function initHistoryEditionsSlider() {
    const slider = document.getElementById('history-editions-slider');
    if (!slider) return;

    const slides = Array.from(slider.querySelectorAll('.history-slide'));
    if (slides.length <= 1) return;

    const dots = Array.from(slider.querySelectorAll('.history-slider-dot'));
    const prevBtn = slider.querySelector('[data-slider-prev]');
    const nextBtn = slider.querySelector('[data-slider-next]');
    const currentCounter = slider.querySelector('[data-slider-current]');
    const parsedInterval = Number.parseInt(slider.dataset.autoplayMs || '4500', 10);
    const intervalMs = Number.isFinite(parsedInterval) && parsedInterval >= 1500 ? parsedInterval : 4500;
    const prefersReducedMotion = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    let currentIndex = slides.findIndex((slide) => slide.classList.contains('is-active'));
    if (currentIndex < 0) currentIndex = 0;

    let timerId = null;

    function goToSlide(targetIndex) {
      const total = slides.length;
      currentIndex = ((targetIndex % total) + total) % total;

      slides.forEach((slide, idx) => {
        const isActive = idx === currentIndex;
        slide.classList.toggle('is-active', isActive);
        slide.setAttribute('aria-hidden', String(!isActive));
      });

      dots.forEach((dot, idx) => {
        const isActive = idx === currentIndex;
        dot.classList.toggle('is-active', isActive);
        dot.setAttribute('aria-current', String(isActive));
      });

      if (currentCounter) {
        currentCounter.textContent = String(currentIndex + 1);
      }
    }

    function stopAutoplay() {
      if (timerId !== null) {
        window.clearInterval(timerId);
        timerId = null;
      }
    }

    function startAutoplay() {
      if (prefersReducedMotion || document.hidden) return;
      stopAutoplay();
      timerId = window.setInterval(() => {
        goToSlide(currentIndex + 1);
      }, intervalMs);
    }

    if (prevBtn) {
      prevBtn.addEventListener('click', () => {
        goToSlide(currentIndex - 1);
        startAutoplay();
      });
    }

    if (nextBtn) {
      nextBtn.addEventListener('click', () => {
        goToSlide(currentIndex + 1);
        startAutoplay();
      });
    }

    dots.forEach((dot) => {
      dot.addEventListener('click', () => {
        const target = Number.parseInt(dot.dataset.slideTo || '0', 10);
        if (Number.isFinite(target)) {
          goToSlide(target);
          startAutoplay();
        }
      });
    });

    slider.addEventListener('keydown', (event) => {
      if (event.key === 'ArrowLeft') {
        event.preventDefault();
        goToSlide(currentIndex - 1);
        startAutoplay();
      } else if (event.key === 'ArrowRight') {
        event.preventDefault();
        goToSlide(currentIndex + 1);
        startAutoplay();
      }
    });

    slider.addEventListener('mouseenter', stopAutoplay);
    slider.addEventListener('mouseleave', startAutoplay);
    slider.addEventListener('focusin', stopAutoplay);
    slider.addEventListener('focusout', (event) => {
      if (!slider.contains(event.relatedTarget)) {
        startAutoplay();
      }
    });

    document.addEventListener('visibilitychange', () => {
      if (document.hidden) {
        stopAutoplay();
      } else {
        startAutoplay();
      }
    });

    goToSlide(currentIndex);
    startAutoplay();
  }

  // Expõe API para ser chamada por atributos inline (onclick)
  window.ArmamentoBelico = {
    setLanguage,
    getLanguage,
    addToCart,
    removeFromCart,
    updateQuantity,
    openCartDrawer,
    closeCartDrawer,
    checkoutWhatsApp,
    checkoutPayPal,
    _entryGateHelpers: {
      ENTRY_GATE_STORAGE_KEY,
      hasAdminLoginBypass,
      readEntryGatePassed,
      markEntryGatePassed,
      shouldShowEntryGate
    },
    _archiveHelpers: {
      ITEMS_PER_PAGE: ARCHIVE_ITEMS_PER_PAGE,
      parseMagazineYear,
      formatMagazineYearLabel,
      buildMagazineYearOptions,
      filterArchiveItems,
      paginateArchiveItems,
      buildPaginationPages,
      parseArchiveQueryParams,
      buildArchiveQueryString
    }
  };

  // Carrega ao término do parse do DOM
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }

})();
