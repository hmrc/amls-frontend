/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package views.businessmatching

import models.Country
import models.businesscustomer.{Address, ReviewDetails}
import models.businessmatching.BusinessActivity.*
import models.businessmatching.BusinessMatchingMsbService.*
import models.businessmatching.*
import org.jsoup.nodes.Element
import org.scalatest.matchers.must.Matchers
import org.scalatest.prop.{TableDrivenPropertyChecks, TableFor3}
import play.api.mvc.{AnyContentAsEmpty, Request}
import play.twirl.api.{Html, HtmlFormat}
import uk.gov.hmrc.govukfrontend.views.viewmodels.content.HtmlContent
import uk.gov.hmrc.govukfrontend.views.viewmodels.summarylist.SummaryList
import utils.AmlsViewSpec
import utils.businessmatching.CheckYourAnswersHelper
import views.Fixture
import views.html.businessmatching.CheckYourAnswersView

import scala.jdk.CollectionConverters.*

class CheckYourAnswersViewSpec extends AmlsViewSpec with Matchers with TableDrivenPropertyChecks {

  trait ViewFixture extends Fixture {
    lazy val checkYourAnswersView: CheckYourAnswersView            = app.injector.instanceOf[CheckYourAnswersView]
    lazy val cyaHelper: CheckYourAnswersHelper                     = app.injector.instanceOf[CheckYourAnswersHelper]
    implicit val requestWithToken: Request[AnyContentAsEmpty.type] = addTokenForView()

    val defaultActivitiesUrl: String = controllers.businessmatching.routes.RegisterServicesController.get().url

    val businessAddress    = Address(
      "line1",
      Some("line2"),
      Some("line3"),
      Some("line4"),
      Some("AB1 2CD"),
      Country("United Kingdom", "GB")
    )
    val ReviewDetailsModel = ReviewDetails(
      "BusinessName",
      Some(BusinessType.LimitedCompany),
      businessAddress,
      "XE0000000000000"
    )

    val TypeOfBusinessModel            = TypeOfBusiness("test")
    val CompanyRegistrationNumberModel = CompanyRegistrationNumber("12345678")

    val frnExistsAndTransformed: Boolean = false
  }

  def checkElementTextIncludes(el: Element, keys: String*): Boolean = {
    val t = el.text()
    keys.foreach { k =>
      t must include(messages(k))
    }
    true
  }

  def checkListContainsItems(parent: Element, keysToFind: Set[String]): Boolean = {
    val texts = parent.select("li").asScala.map((el: Element) => el.text()).toSet
    texts must be(keysToFind.map(k => messages(k)))
    true
  }

  "businessmatching view" must {
    "have correct title when presubmission" in new ViewFixture {

      def view: HtmlFormat.Appendable = checkYourAnswersView(SummaryList(Seq.empty), None, true, frnExistsAndTransformed)

      doc.title       must startWith("Check your answers before starting your application" + " - " + "Pre-application")
      heading.html    must be("Check your answers before starting your application")
      subHeading.html must include("Pre-application")

    }

    "have correct title when not presubmission" in new ViewFixture {

      def view: HtmlFormat.Appendable = checkYourAnswersView(SummaryList(Seq.empty), None, false, frnExistsAndTransformed)

      doc.title       must startWith("Check your answers" + " - " + "Update information")
      heading.html    must be("Check your answers")
      subHeading.html must include("Update information")
    }

    "include the provided data when all registered services are selected for a Limited Company" in new ViewFixture {

      val msbServices           = BusinessMatchingMsbServices(
        Set(TransmittingMoney, CurrencyExchange, ChequeCashingNotScrapMetal, ChequeCashingScrapMetal, ForeignExchange)
      )
      val allBusinessActivities = BusinessActivities(
        Set(
          AccountancyServices,
          ArtMarketParticipant,
          BillPaymentServices,
          EstateAgentBusinessService,
          HighValueDealing,
          MoneyServiceBusiness,
          TrustAndCompanyServices,
          TelephonePaymentService
        )
      )

      val appliedForFrnModel = BusinessAppliedForFrnYes("123456")

      val testBusinessMatching = BusinessMatching(
        Some(ReviewDetailsModel),
        Some(allBusinessActivities),
        Some(msbServices),
        Some(TypeOfBusinessModel),
        Some(CompanyRegistrationNumberModel),
        Some(appliedForFrnModel)
      )

      val isPreSubmission = true

      val summaryList: SummaryList   = cyaHelper.createSummaryList(
        testBusinessMatching,
        isPreSubmission,
        isPending = false
      )
      val submitButton: Option[Html] = cyaHelper.getSubmitButton(
        testBusinessMatching.businessAppliedForFrn,
        isPreSubmission,
        testBusinessMatching.preAppComplete
      )

      def view: HtmlFormat.Appendable = checkYourAnswersView(summaryList, submitButton, isPreSubmission, frnExistsAndTransformed)

      val sectionChecks: TableFor3[String, Element => Boolean, String] = Table[String, Element => Boolean, String](
        ("title key", "check", "editLink"),
        (
          "businessmatching.summary.business.address.lbl",
          checkElementTextIncludes(_, "line1", "line2", "line3", "line4", "AB1 2CD", "United Kingdom"),
          ""
        ),
        (
          "businessmatching.registrationnumber.lbl",
          checkElementTextIncludes(_, "12345678"),
          controllers.businessmatching.routes.CompanyRegistrationNumberController.get(true).toString
        ),
        (
          "businessmatching.registerservices.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              "businessmatching.registerservices.servicename.lbl.01",
              "businessmatching.registerservices.servicename.lbl.02",
              "businessmatching.registerservices.servicename.lbl.03",
              "businessmatching.registerservices.servicename.lbl.04",
              "businessmatching.registerservices.servicename.lbl.05",
              "businessmatching.registerservices.servicename.lbl.06",
              "businessmatching.registerservices.servicename.lbl.07",
              "businessmatching.registerservices.servicename.lbl.08"
            )
          ),
          defaultActivitiesUrl
        ),
        (
          "businessmatching.services.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              "businessmatching.services.list.lbl.01",
              "businessmatching.services.list.lbl.02",
              "businessmatching.services.list.lbl.03",
              "businessmatching.services.list.lbl.04",
              "businessmatching.services.list.lbl.05"
            )
          ),
          controllers.businessmatching.routes.MsbSubSectorsController.get(true).toString
        ),
        (
          "businessmatching.frn.title",
          checkElementTextIncludes(_, "Yes"),
          ""
        ),
        (
          "businessmatching.frn.number.cya.title",
          checkElementTextIncludes(_, "123456"),
          controllers.businessmatching.routes.FrnNumberController.get(true).toString
        )
      )

      html must not include messages("businessmatching.typeofbusiness.title")
      html must not include messages("button.logout")
      html must include(messages("businessmatching.button.confirm.start"))

      val sections = doc.select(".govuk-summary-list__row").asScala.zipWithIndex

      for ((section, index) <- sections) {
        val (key, check, editLink) = sectionChecks(index)

        section.select("dt").text()                                   must be(messages(key))
        check(section)                                                must be(true)
        section.select(".govuk-summary-list__actions a").attr("href") must be(editLink)
      }
    }

    "include the provided data when all registered services are selected for a Limited Company and FRN is transformed" in new ViewFixture {

      val msbServices           = BusinessMatchingMsbServices(
        Set(TransmittingMoney, CurrencyExchange, ChequeCashingNotScrapMetal, ChequeCashingScrapMetal, ForeignExchange)
      )
      val allBusinessActivities = BusinessActivities(
        Set(
          AccountancyServices,
          ArtMarketParticipant,
          BillPaymentServices,
          EstateAgentBusinessService,
          HighValueDealing,
          MoneyServiceBusiness,
          TrustAndCompanyServices,
          TelephonePaymentService
        )
      )

      val appliedForFrnModel = BusinessAppliedForFrnYes("123456")

      val testBusinessMatching = BusinessMatching(
        Some(ReviewDetailsModel),
        Some(allBusinessActivities),
        Some(msbServices),
        Some(TypeOfBusinessModel),
        Some(CompanyRegistrationNumberModel),
        Some(appliedForFrnModel)
      )

      val isPreSubmission = true

      val summaryList: SummaryList   = cyaHelper.createSummaryList(
        testBusinessMatching,
        isPreSubmission,
        isPending = false
      )
      val submitButton: Option[Html] = cyaHelper.getSubmitButton(
        testBusinessMatching.businessAppliedForFrn,
        isPreSubmission,
        testBusinessMatching.preAppComplete
      )

      def view: HtmlFormat.Appendable = checkYourAnswersView(summaryList, submitButton, isPreSubmission, frnExistsAndTransformed=true)

      val sectionChecks: TableFor3[String, Element => Boolean, String] = Table[String, Element => Boolean, String](
        ("title key", "check", "editLink"),
        (
          "businessmatching.summary.business.address.lbl",
          checkElementTextIncludes(_, "line1", "line2", "line3", "line4", "AB1 2CD", "United Kingdom"),
          ""
        ),
        (
          "businessmatching.registrationnumber.lbl",
          checkElementTextIncludes(_, "12345678"),
          controllers.businessmatching.routes.CompanyRegistrationNumberController.get(true).toString
        ),
        (
          "businessmatching.registerservices.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              "businessmatching.registerservices.servicename.lbl.01",
              "businessmatching.registerservices.servicename.lbl.02",
              "businessmatching.registerservices.servicename.lbl.03",
              "businessmatching.registerservices.servicename.lbl.04",
              "businessmatching.registerservices.servicename.lbl.05",
              "businessmatching.registerservices.servicename.lbl.06",
              "businessmatching.registerservices.servicename.lbl.07",
              "businessmatching.registerservices.servicename.lbl.08"
            )
          ),
          defaultActivitiesUrl
        ),
        (
          "businessmatching.services.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              "businessmatching.services.list.lbl.01",
              "businessmatching.services.list.lbl.02",
              "businessmatching.services.list.lbl.03",
              "businessmatching.services.list.lbl.04",
              "businessmatching.services.list.lbl.05"
            )
          ),
          controllers.businessmatching.routes.MsbSubSectorsController.get(true).toString
        ),
        (
          "businessmatching.frn.title",
          checkElementTextIncludes(_, "Yes"),
          ""
        ),
        (
          "businessmatching.frn.number.cya.title",
          checkElementTextIncludes(_, "123456"),
          controllers.businessmatching.routes.FrnNumberController.get(true).toString
        )
      )

      html must not include messages("businessmatching.typeofbusiness.title")
      html must not include messages("button.logout")
      html must include(messages("businessmatching.button.confirm.start"))
      doc.getElementById("frn_detail").text() must include(messages("businessmatching.frn.cya.details.summary"))

      val sections = doc.select(".govuk-summary-list__row").asScala.zipWithIndex

      for ((section, index) <- sections) {
        val (key, check, editLink) = sectionChecks(index)

        section.select("dt").text()                                   must be(messages(key))
        check(section)                                                must be(true)
        section.select(".govuk-summary-list__actions a").attr("href") must be(editLink)
      }
    }

    "include the provided data when all registered services are selected with no Money Service Business for a Limited Company" in new ViewFixture {

      val businessActivitiesNoMoneyServiceBusiness = BusinessActivities(
        Set(
          AccountancyServices,
          ArtMarketParticipant,
          BillPaymentServices,
          EstateAgentBusinessService,
          HighValueDealing,
          TrustAndCompanyServices,
          TelephonePaymentService
        )
      )

      val testBusinessMatching = BusinessMatching(
        Some(ReviewDetailsModel),
        Some(businessActivitiesNoMoneyServiceBusiness),
        companyRegistrationNumber = Some(CompanyRegistrationNumberModel)
      )

      val isPreSubmission = true

      val summaryList: SummaryList = cyaHelper.createSummaryList(
        testBusinessMatching,
        isPreSubmission,
        isPending = false
      )
      val submitButton = cyaHelper.getSubmitButton(
        testBusinessMatching.businessAppliedForFrn,
        isPreSubmission,
        testBusinessMatching.preAppComplete
      )

      def view: HtmlFormat.Appendable = checkYourAnswersView(summaryList, submitButton, isPreSubmission, frnExistsAndTransformed)

      val sectionChecks = Table[String, Element => Boolean, String](
        ("title key", "check", "editLink"),
        (
          "businessmatching.summary.business.address.lbl",
          checkElementTextIncludes(_, "line1", "line2", "line3", "line4", "AB1 2CD", "United Kingdom"),
          ""
        ),
        (
          "businessmatching.registrationnumber.lbl",
          checkElementTextIncludes(_, "12345678"),
          controllers.businessmatching.routes.CompanyRegistrationNumberController.get(true).toString
        ),
        (
          "businessmatching.registerservices.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              "businessmatching.registerservices.servicename.lbl.01",
              "businessmatching.registerservices.servicename.lbl.02",
              "businessmatching.registerservices.servicename.lbl.03",
              "businessmatching.registerservices.servicename.lbl.04",
              "businessmatching.registerservices.servicename.lbl.05",
              "businessmatching.registerservices.servicename.lbl.07",
              "businessmatching.registerservices.servicename.lbl.08"
            )
          ),
          defaultActivitiesUrl
        )
      )

      html must not include messages("businessmatching.typeofbusiness.title")
      html must not include messages("button.logout")
      html must include(messages("businessmatching.summary.noedit.anchortext"))

      val sections = doc.select(".govuk-summary-list__row").asScala.zipWithIndex

      for ((section, index) <- sections) {
        val (key, check, editLink) = sectionChecks(index)

        section.select("dt").text()                                   must be(messages(key))
        check(section)                                                must be(true)
        section.select(".govuk-summary-list__actions a").attr("href") must be(editLink)
      }
    }

    "include the provided data for an UnincorporatedBody with No MSB Services" in new ViewFixture {

      val businessActivitiesWithoutMSB                     = BusinessActivities(Set(TrustAndCompanyServices, TelephonePaymentService))
      val reviewDetailsAsUnincorporatedBody: ReviewDetails = ReviewDetailsModel.copy(
        businessType = Some(BusinessType.UnincorporatedBody)
      )

      val testBusinessMatching = BusinessMatching(
        Some(reviewDetailsAsUnincorporatedBody),
        Some(businessActivitiesWithoutMSB),
        None,
        Some(TypeOfBusinessModel),
        Some(CompanyRegistrationNumberModel),
        Some(BusinessAppliedForFrnNo)
      )

      val isPreSubmission = true

      val summaryList: SummaryList   = cyaHelper.createSummaryList(
        testBusinessMatching,
        isPreSubmission,
        isPending = false
      )
      val submitButton: Option[Html] = cyaHelper.getSubmitButton(
        testBusinessMatching.businessAppliedForFrn,
        isPreSubmission,
        testBusinessMatching.preAppComplete
      )

      def view: HtmlFormat.Appendable = checkYourAnswersView(summaryList, submitButton, isPreSubmission, frnExistsAndTransformed)

      val sectionChecks = Table[String, Element => Boolean, String](
        ("title key", "check", "editLink"),
        (
          "businessmatching.summary.business.address.lbl",
          checkElementTextIncludes(_, "line1", "line2", "line3", "line4", "AB1 2CD", "United Kingdom"),
          ""
        ),
        (
          "businessmatching.typeofbusiness.cya.lbl",
          checkElementTextIncludes(_, "test"),
          controllers.businessmatching.routes.TypeOfBusinessController.get(true).toString
        ),
        (
          "businessmatching.registerservices.cya.lbl",
          checkListContainsItems(
            _,
            Set(
              s"businessmatching.registerservices.servicename.lbl.${TrustAndCompanyServices.value}",
              s"businessmatching.registerservices.servicename.lbl.${TelephonePaymentService.value}"
            )
          ),
          defaultActivitiesUrl
        )
      )

      html must not include messages("businessmatching.services.title")
      html must not include messages("businessmatching.registrationnumber.title")
      html must include(messages("button.logout"))
      html must not include messages("businessmatching.button.confirm.start")

      val sections = doc.select(".govuk-summary-list__row").asScala.zipWithIndex

      for ((section, index) <- sections) {
        val (key, check, editLink) = sectionChecks(index)
        section.select("dt").text()                                   must be(messages(key))
        check(section)                                                must be(true)
        section.select(".govuk-summary-list__actions a").attr("href") must be(editLink)
      }
    }
  }
}
