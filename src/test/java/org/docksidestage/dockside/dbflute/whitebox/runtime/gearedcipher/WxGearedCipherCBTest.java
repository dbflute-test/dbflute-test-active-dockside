package org.docksidestage.dockside.dbflute.whitebox.runtime.gearedcipher;

import java.util.Arrays;
import java.util.List;

import org.dbflute.cbean.cipher.CipherFunctionFilter;
import org.dbflute.cbean.cipher.GearedCipherManager;
import org.dbflute.cbean.result.ListResultBean;
import org.dbflute.dbmeta.info.ColumnInfo;
import org.docksidestage.dockside.dbflute.allcommon.DBFluteConfig;
import org.docksidestage.dockside.dbflute.bsentity.dbmeta.MemberDbm;
import org.docksidestage.dockside.dbflute.exbhv.MemberBhv;
import org.docksidestage.dockside.dbflute.exbhv.PurchaseBhv;
import org.docksidestage.dockside.dbflute.exentity.Member;
import org.docksidestage.dockside.dbflute.exentity.Purchase;
import org.docksidestage.dockside.unit.UnitContainerTestCase;

/**
 * @author jflute
 * @since 1.3.2 (2026/12/03 Thursday at maihamaf)
 */
public class WxGearedCipherCBTest extends UnitContainerTestCase {

    // _/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/_/
    // big test is existing in this test project: 
    // https://github.com/dbflute-test/dbflute-test-dbms-mysql
    //
    // in dockside, for basic test
    // _/_/_/_/_/_/_/_/

    // ===================================================================================
    //                                                                           Attribute
    //                                                                           =========
    private MemberBhv memberBhv;
    private PurchaseBhv purchaseBhv;

    // ===================================================================================
    //                                                                            Settings
    //                                                                            ========
    @Override
    public void setUp() throws Exception {
        super.setUp();
        DBFluteConfig config = DBFluteConfig.getInstance();
        config.unlock();

        GearedCipherManager gearedCipherManager = prepareGearedCipherManager();
        DBFluteConfig.getInstance().setGearedCipherManager(gearedCipherManager);

        adjustExistingMemberName();
    }

    private GearedCipherManager prepareGearedCipherManager() {
        GearedCipherManager gearedCipherManager = new GearedCipherManager();
        ColumnInfo memberNameInfo = MemberDbm.getInstance().columnMemberName();
        gearedCipherManager.addFunctionFilter(memberNameInfo, new CipherFunctionFilter() {
            @Override
            public String encrypt(String valueExp) {
                return "concat(" + valueExp + ", '@')";
            }

            @Override
            public String decrypt(String valueExp) {
                return "rtrim(" + valueExp + ", '@')";
            }
        });
        return gearedCipherManager;
    }

    // ===================================================================================
    //                                                                         Basic Query
    //                                                                         ===========
    public void test_GearedCipherManager_CB_equal() {
        // ## Arrange ##
        // ## Act ##
        Member member = memberBhv.selectEntity(cb -> {
            cb.query().setMemberName_Equal("Stojkovic");
        }).orElseThrow();

        // ## Assert ##
        assertEquals("Stojkovic", member.getMemberName());
    }

    public void test_GearedCipherManager_CB_notEqual() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().setMemberName_NotEqual("Stojkovic");
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        for (Member member : memberList) {
            Integer memberId = member.getMemberId();
            log("memberId=" + memberId);
            assertNotSame(1, memberId);
        }
    }

    public void test_GearedCipherManager_CB_greaterEqual() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().setMemberName_GreaterEqual("Sss");
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        for (Member member : memberList) {
            Integer memberId = member.getMemberId();
            log("memberId=" + memberId + ", memberName=" + member.getMemberName());
            if (memberId.equals(1)) {
                markHere("called");
            }
        }
        assertMarked("called");
    }

    public void test_GearedCipherManager_CB_likeSearch() {
        // ## Arrange ##
        // ## Act ##
        Member member = memberBhv.selectEntity(cb -> {
            cb.query().setMemberName_LikeSearch("Stoj", op -> op.likePrefix());
        }).orElseThrow();

        // ## Assert ##
        assertEquals("Stojkovic", member.getMemberName());
    }

    public void test_GearedCipherManager_CB_notLikeSearch() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().setMemberName_NotLikeSearch("Stoj", op -> op.likePrefix());
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        for (Member member : memberList) {
            assertNotSame("Stojkovic", member.getMemberName());
        }
    }

    public void test_GearedCipherManager_CB_inScope() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().setMemberName_InScope(Arrays.asList("Stojkovic", "Savicevic"));
            cb.query().addOrderBy_MemberId_Asc();
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        assertEquals("Stojkovic", memberList.get(0).getMemberName());
        assertEquals("Savicevic", memberList.get(1).getMemberName());
    }

    public void test_GearedCipherManager_CB_notInScope() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().setMemberName_NotInScope(Arrays.asList("Stojkovic", "Savicevic"));
            cb.query().addOrderBy_MemberId_Asc();
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        for (Member member : memberList) {
            assertNotSame("Stojkovic", member.getMemberName());
            assertNotSame("Savicevic", member.getMemberName());
        }
    }

    // -----------------------------------------------------
    //                                          Relationship
    //                                          ------------
    public void test_GearedCipherManager_CB_relationship() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Purchase> purchaseList = purchaseBhv.selectList(cb -> {
            cb.setupSelect_Member();
            cb.orScopeQuery(orCB -> {
                orCB.query().queryMember().setMemberName_Equal("Stojkovic");
                orCB.query().queryMember().setMemberName_LikeSearch("Savi", op -> op.likePrefix());
            });
            cb.query().queryMember().addOrderBy_MemberName_Desc();
            cb.query().addOrderBy_PurchaseId_Asc();
        });

        // ## Assert ##
        assertHasAnyElement(purchaseList);
        for (Purchase purchase : purchaseList) {
            log(purchase.getPurchaseId() + ", " + purchase.getMember().orElseThrow().getMemberName());
        }
        List<Member> memberList = purchaseBhv.pulloutMember(purchaseList);
        assertEquals("Stojkovic", memberList.get(0).getMemberName());
        assertEquals("Savicevic", memberList.get(1).getMemberName());
        assertEquals(2, memberList.size());
    }

    // ===================================================================================
    //                                                                       Special Query
    //                                                                       =============
    // #hope jflute quit SQL visial check, assert SQL string (2026/12/04)
    public void test_GearedCipherManager_CB_columnQuery() {
        // ## Arrange ##
        int countAll = memberBhv.selectCount(cb -> {});

        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            // SQL visial check
            // rtrim(dfloc.MEMBER_NAME, '@') = rtrim(dfloc.MEMBER_NAME, '@')
            cb.columnQuery(colCB -> colCB.specify().columnMemberName()) // no filter
                    .equal(colCB -> colCB.specify().columnMemberName());
            // rtrim(dfloc.MEMBER_NAME, '@') >= coalesce(rtrim(dfloc.MEMBER_NAME, '@'), 'sea')
            cb.columnQuery(colCB -> colCB.specify().columnMemberName()) // no filter
                    .greaterEqual(colCB -> colCB.specify().columnMemberName())
                    .convert(op -> op.coalesce("sea"));
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        assertEquals(countAll, memberList.size());
    }

    public void test_GearedCipherManager_CB_scalarCondtion() {
        // ## Arrange ##
        // ## Act ##
        Member member = memberBhv.selectEntity(cb -> {
            // SQL visial check
            // rtrim(dfloc.MEMBER_NAME, '@') = (select max(rtrim(sub1loc.MEMBER_NAME, '@'))
            cb.query().scalar_Equal().max(scalarCB -> {
                scalarCB.specify().columnMemberName();
                scalarCB.query().setMemberId_Equal(1);
            });
            // rtrim(dfloc.MEMBER_NAME, '@') >= (select max(rtrim(sub1loc.MEMBER_NAME, '@'))
            cb.query().scalar_GreaterEqual().max(scalarCB -> {
                scalarCB.specify().columnMemberName();
                scalarCB.query().setMemberId_Equal(1);
            });
            cb.query().setMemberId_Equal(1);
        }).orElseThrow();

        // ## Assert ##
        assertEquals("Stojkovic", member.getMemberName());
    }

    // ===================================================================================
    //                                                                            Order By
    //                                                                            ========
    public void test_GearedCipherManager_CB_orderBy_basic() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().addOrderBy_MemberName_Asc();
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        assertOrder(memberList, orderBy -> {
            orderBy.asc(mb -> mb.getMemberName());
        });
        for (Member member : memberList) {
            log(member.getMemberName());
        }
    }

    public void test_GearedCipherManager_CB_orderBy_second() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().addOrderBy_Birthdate_Desc();
            cb.query().addOrderBy_MemberName_Asc();
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        assertOrder(memberList, orderBy -> {
            orderBy.desc(mb -> mb.getBirthdate()).asc(mb -> mb.getMemberName());
        });
        for (Member member : memberList) {
            log(member.getBirthdate(), member.getMemberName());
        }
    }

    public void test_GearedCipherManager_CB_orderBy_manualOrder() {
        // ## Arrange ##
        // ## Act ##
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {
            cb.query().addOrderBy_MemberName_Asc().withManualOrder(op -> {
                op.acceptOrderValueList(Arrays.asList("Stojkovic"));
            });
            cb.query().addOrderBy_Birthdate_Desc();

            // no order change, visual check
            cb.query().addOrderBy_MemberName_Asc().withManualOrder(op -> {
                op.when_IsNotNull();
                op.when_IsNull();
                op.when_NotEqual("Stojkovic");
            });
        });

        // ## Assert ##
        assertHasAnyElement(memberList);
        assertEquals("Stojkovic", memberList.get(0).getMemberName());
        for (Member member : memberList) {
            log(member.getMemberName(), member.getBirthdate());
        }
    }

    // ===================================================================================
    //                                                                         Test Helper
    //                                                                         ===========
    private void adjustExistingMemberName() {
        ListResultBean<Member> memberList = memberBhv.selectList(cb -> {});
        for (Member member : memberList) {
            member.setMemberName(member.getMemberName()); // to encrypt
            memberBhv.updateNonstrict(member);
        }
    }
}
